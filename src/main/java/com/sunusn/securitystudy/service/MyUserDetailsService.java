package com.sunusn.securitystudy.service;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class MyUserDetailsService implements UserDetailsService {

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // 账号：admin 密码：123456
        // 这个字符串是123456加密后的BCrypt密码
        if ("admin".equals(username)) {
            return User.withUsername("admin")
                    .password("{bcrypt}$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi")
                    .roles("ADMIN")
                    .build();
        }
        if ("user".equals(username)) {
            return User.withUsername("user")
                    .password("{bcrypt}$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi")
                    .roles("USER")
                    .build();
        }
        // 查不到抛出异常
        throw new UsernameNotFoundException("用户名不存在");
    }
}
