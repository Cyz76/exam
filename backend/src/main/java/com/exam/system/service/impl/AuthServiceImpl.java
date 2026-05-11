package com.exam.system.service.impl;

import com.exam.system.dto.LoginRequest;
import com.exam.system.security.JwtUtils;
import com.exam.system.security.LoginUser;
import com.exam.system.service.AuthService;
import com.exam.system.service.RedisService;
import com.exam.system.service.UserService;
import com.exam.system.vo.LoginResponse;
import com.exam.system.vo.UserVO;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;
    private final RedisService redisService;
    private final UserService userService;

    @Override
    public LoginResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
        LoginUser principal = (LoginUser) authentication.getPrincipal();
        List<String> roles = principal.getAuthorities().stream()
                .map(authority -> authority.getAuthority().replace("ROLE_", ""))
                .toList();
        String token = jwtUtils.createToken(principal.getId(), principal.getUsername(), roles);
        return new LoginResponse(token, jwtUtils.getExpiresAt(token), userService.getById(principal.getId()));
    }

    @Override
    public UserVO me() {
        return userService.currentUser();
    }

    @Override
    public void logout(String bearerToken) {
        if (!StringUtils.hasText(bearerToken) || !bearerToken.startsWith("Bearer ")) {
            return;
        }
        String token = bearerToken.substring(7);
        try {
            Claims claims = jwtUtils.parse(token);
            redisService.set("exam:token:blacklist:" + claims.getId(), "1",
                    Duration.ofSeconds(jwtUtils.secondsUntilExpiration(token)));
        } catch (Exception ignored) {
            // Logout should be idempotent for expired or malformed tokens.
        }
    }
}
