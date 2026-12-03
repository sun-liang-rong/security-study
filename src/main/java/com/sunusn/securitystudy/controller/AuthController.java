package com.sunusn.securitystudy.controller;

import com.sunusn.securitystudy.common.Result;
import com.sunusn.securitystudy.dto.qo.LoginReq;
import com.sunusn.securitystudy.service.AuthService;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    @Resource
    private AuthService authService;
    @PostMapping("/login")
    public Result<Map<String, String>> login(@RequestBody LoginReq loginReq) {
        // 认证
        return authService.login(loginReq);
    }
}
