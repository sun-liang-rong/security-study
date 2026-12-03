package com.sunusn.securitystudy.service;

import com.sunusn.securitystudy.common.Result;
import com.sunusn.securitystudy.dto.qo.LoginReq;
import jakarta.annotation.Resource;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

@Service
public class AuthService {
    @Resource
    private JwtService jwtService;
    @Resource
    private AuthenticationManager authenticationManager;
    public Result<Map<String, String>> login(@RequestBody LoginReq loginReq) {
        // 认证
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginReq.getUsername(), loginReq.getPassword())
        );
        // 认证成功拿到用户信息
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        // 生成token
        String token = jwtService.generateToken(userDetails.getUsername());


        // 返回token
        return Result.success(Map.of("token", token));
    }
}
