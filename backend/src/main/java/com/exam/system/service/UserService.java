package com.exam.system.service;

import com.exam.system.common.PageResult;
import com.exam.system.dto.PageQuery;
import com.exam.system.dto.RegisterRequest;
import com.exam.system.dto.UserStatusRequest;
import com.exam.system.dto.UserUpdateRequest;
import com.exam.system.vo.UserVO;

public interface UserService {
    UserVO register(RegisterRequest request);

    PageResult<UserVO> page(PageQuery query);

    UserVO getById(Long id);

    UserVO update(Long id, UserUpdateRequest request);

    void updateStatus(Long id, UserStatusRequest request);

    UserVO currentUser();
}
