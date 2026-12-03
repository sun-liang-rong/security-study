# Spring Security 入门：跟着本项目走一遍 JWT 登录

先记住一句话：**登录时，用账号密码换 JWT；访问受保护接口时，用 JWT 证明你是谁。**

- **认证**：确认你是谁，例如你是不是 `admin`。
- **授权**：确认你能做什么，例如只有 `ADMIN` 才能访问管理接口。

当前项目已经实现登录和 JWT 认证。除了登录接口，其他请求都要求认证，但还没有按角色区分具体接口。下面先走通两条请求链路，再动手加一个接口观察区别。

## 1. 第一次请求：账号密码换 JWT

```mermaid
flowchart TD
    A["POST /api/auth/login"] --> B["JWT 过滤器：没有令牌，继续请求"]
    B --> C["SecurityConfig：登录接口允许匿名访问"]
    C --> D["AuthController：接收账号密码"]
    D --> E["AuthenticationManager：委托认证"]
    E --> F["DaoAuthenticationProvider：查用户、验密码"]
    F --> G["JwtService：签发 JWT 并返回给客户端"]
```

1. **请求先经过安全过滤器链。** 登录请求通常没有 `Authorization` 请求头，`JwtAuthenticationFilter` 不做 JWT 认证，直接交给后续过滤器。`SecurityConfig` 里的 `permitAll()` 允许匿名请求到达登录接口。**允许尝试登录，不等于跳过密码验证，也不等于跳过过滤器。**
2. **控制器发起认证。** `AuthController.login()` 读取 JSON 里的用户名和密码，构造 `UsernamePasswordAuthenticationToken`，再调用 `authenticationManager.authenticate(...)`。这个 `Token` 是 Spring Security 内部用于传递认证信息的 Java 对象，不是发给客户端的 JWT。
3. **认证提供者查用户并验证密码。** `DaoAuthenticationProvider` 调用 `MyUserDetailsService.loadUserByUsername()`，拿到用户的密码哈希和角色。`UserDetailsService` 只负责查用户；认证提供者通过密码编码器比较输入的密码和保存的哈希。`{bcrypt}` 是存储格式里的编码器标识，不是用户输入的密码的一部分。
4. **认证通过后签发 JWT。** 控制器从认证结果取出用户，再调用 `JwtService.generateToken()`。当前 JWT 记录用户名（`sub`）、签发时间和过期时间，使用服务器密钥签名，有效期为 1 小时。JWT 没有存密码，也没有存角色。

### 为什么外部地址有 `/api`，放行规则却没有？

`application.yaml` 把 `/api` 配置为应用的 `context-path`。所以客户端访问 `POST /api/auth/login`，而 `SecurityConfig` 匹配的是去掉上下文路径后的 `/auth/login`。如果放行规则写成 `/api/auth/login`，登录请求不会命中它，而会落到 `anyRequest().authenticated()`。

## 2. 后续请求：带 JWT 访问接口

```mermaid
flowchart TD
    A["客户端发送 Authorization: Bearer JWT"] --> B["JwtAuthenticationFilter：验证签名和过期时间"]
    B --> C["根据 JWT 中的用户名加载用户和角色"]
    C --> D["把已认证身份放进 SecurityContext"]
    D --> E["Spring Security 检查访问规则"]
    E --> F["通过后进入控制器"]
```

过滤器里最重要的是这句：

```java
SecurityContextHolder.getContext().setAuthentication(authenticationToken);
```

它告诉 Spring Security：**这次请求的用户身份已经确认，后面可以据此判断权限。** 这个阶段不再检查用户密码。过滤器验证 JWT 后，查到用户和角色，构造已认证的对象并放入 `SecurityContext`。

本项目配置了 `SessionCreationPolicy.STATELESS`：不会用 HTTP Session 保存登录身份。一次请求认证成功，不代表下一次请求也已认证；每次访问受保护接口都要带上 JWT。

## 3. 动手练习：观察 200、401 和 403

### 先跑通登录

在项目根目录启动应用：

```bash
./mvnw spring-boot:run
```

在另一个终端，用本地练习账号登录。JWT 位于响应 JSON 的 `data.token`，下面用 `jq` 提取并保存它：

```bash
TOKEN=$(curl -fsS 'http://localhost:8080/api/auth/login' \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"123456"}' | jq -er '.data.token')
```

如果应用使用其他端口，把命令里的 `8080` 改成实际端口。项目内置账号和密钥仅用于本地学习，不要用于生产环境。

### 加一个接口，看服务端如何识别你

当前代码只有登录接口。把下面的方法加入 `AuthController`，并导入 `java.security.Principal` 和 `org.springframework.web.bind.annotation.GetMapping`：

```java
@GetMapping("/me")
public String me(Principal principal) {
    return principal.getName();
}
```

重启后，使用同一终端里的 `TOKEN` 对比两次请求。如果令牌已过期，重新登录获取。

```bash
curl -i 'http://localhost:8080/api/auth/me'
curl -i 'http://localhost:8080/api/auth/me' -H "Authorization: Bearer $TOKEN"
```

| 请求 | 预期结果 | 如何理解 |
| --- | --- | --- |
| 不带 JWT | `401` | 还没有确认你的身份 |
| 带有效的 `admin` JWT | `200`，响应体是 `admin` | 身份已确认，访问规则允许 |

接着在 `me()` 上加 `@PreAuthorize("hasRole('ADMIN')")`，导入 `org.springframework.security.access.prepost.PreAuthorize`。项目已开启 `@EnableMethodSecurity`。把登录命令里的用户名换成 `user`，用新令牌访问同一个接口：预期返回 `403`。这次系统知道你是谁，但你的角色不够。再用 `admin` 令牌对照，预期仍是 `200`。

## 4. 断点和排错

| 想弄懂什么 | 去哪里打断点 | 观察什么 |
| --- | --- | --- |
| 登录请求是否到达控制器 | [AuthController.java](src/main/java/com/sunusn/securitystudy/controller/AuthController.java) 的 `login()` | 如果直接返回 `401` 且断点没命中，先检查安全规则和过滤器 |
| 密码验证前查到了什么 | [MyUserDetailsService.java](src/main/java/com/sunusn/securitystudy/service/MyUserDetailsService.java) 的 `loadUserByUsername()` | 返回对象的用户名、密码哈希和角色 |
| JWT 何时被签发、验证 | [JwtService.java](src/main/java/com/sunusn/securitystudy/service/JwtService.java) 的 `generateToken()` 和 `parseToken()` | 前者在登录成功后执行，后者在处理带 JWT 的请求时执行 |
| 当前请求何时获得身份 | [JwtAuthenticationFilter.java](src/main/java/com/sunusn/securitystudy/filter/JwtAuthenticationFilter.java) 的 `setAuthentication(...)` | 对比带令牌和不带令牌的请求，观察哪一次会写入身份 |
| 一个请求为什么被拒绝 | [SecurityConfig.java](src/main/java/com/sunusn/securitystudy/config/SecurityConfig.java) 的授权和异常处理配置 | 区分路径没匹配、尚未认证和权限不足 |

这个项目已经遇到过三个典型问题：

- **启动时报缺少 `UserDetailsService` Bean**：实现接口并不会自动注册到 Spring 容器，要确认 `MyUserDetailsService` 有 `@Service` 并处于组件扫描范围内。
- **登录地址看起来对，却返回 `401`**：先确认外部路径和应用内匹配路径，再看 JWT 过滤器。无令牌分支调用 `filterChain.doFilter(...)` 后需要 `return`，否则会继续操作空请求头。
- **报密码缺少编码前缀**：当前保存的是 BCrypt 哈希，所以前缀应该是 `{bcrypt}`，而不是用 `{noop}` 改成明文比较。

运行 `./mvnw -B test` 可以验证仓库里的真实登录测试、JWT 校验和路径规则。`/me` 是上面的动手练习，不是仓库自带接口。
