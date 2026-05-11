package com.exam.system.service;

import com.exam.system.dto.LoginRequest;
import com.exam.system.vo.LoginResponse;
import com.exam.system.vo.UserVO;

public interface AuthService {
    LoginResponse login(LoginRequest request);

    UserVO me();

    void logout(String bearerToken);
}
