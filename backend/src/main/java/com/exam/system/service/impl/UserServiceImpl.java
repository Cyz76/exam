package com.exam.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.exam.system.common.PageResult;
import com.exam.system.dto.PageQuery;
import com.exam.system.dto.RegisterRequest;
import com.exam.system.dto.UserStatusRequest;
import com.exam.system.dto.UserUpdateRequest;
import com.exam.system.converter.UserConvert;
import com.exam.system.entity.Role;
import com.exam.system.entity.User;
import com.exam.system.entity.UserRole;
import com.exam.system.enums.RoleCode;
import com.exam.system.exception.BusinessException;
import com.exam.system.exception.ErrorCode;
import com.exam.system.mapper.RoleMapper;
import com.exam.system.mapper.UserMapper;
import com.exam.system.mapper.UserRoleMapper;
import com.exam.system.service.UserService;
import com.exam.system.utils.SecurityUtils;
import com.exam.system.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final UserConvert userConvert;

    @Override
    @Transactional
    public UserVO register(RegisterRequest request) {
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, request.getUsername()));
        if (exists > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "用户名已存在");
        }
        String roleCode = StringUtils.hasText(request.getRoleCode()) ? request.getRoleCode() : RoleCode.STUDENT.name();
        if (!RoleCode.STUDENT.name().equals(roleCode)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "公开注册仅支持学生角色");
        }
        User user = new User();
        user.setUsername(request.getUsername());
        user.setNickname(request.getNickname());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setStatus(1);
        userMapper.insert(user);
        assignRole(user.getId(), roleCode);
        return getById(user.getId());
    }

    @Override
    public PageResult<UserVO> page(PageQuery query) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.and(w -> w.like(User::getUsername, query.getKeyword())
                    .or()
                    .like(User::getNickname, query.getKeyword()));
        }
        wrapper.orderByDesc(User::getCreatedAt);
        Page<User> page = userMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<UserVO> records = page.getRecords().stream().map(this::toVO).toList();
        return new PageResult<>(page.getTotal(), page.getCurrent(), page.getSize(), records);
    }

    @Override
    public UserVO getById(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return toVO(user);
    }

    @Override
    public UserVO update(Long id, UserUpdateRequest request) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        user.setNickname(request.getNickname());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        userMapper.updateById(user);
        return getById(id);
    }

    @Override
    public void updateStatus(Long id, UserStatusRequest request) {
        if (request.getStatus() != 0 && request.getStatus() != 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "状态仅支持 0 或 1");
        }
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        user.setStatus(request.getStatus());
        userMapper.updateById(user);
    }

    @Override
    public UserVO currentUser() {
        return getById(SecurityUtils.currentUserId());
    }

    private void assignRole(Long userId, String roleCode) {
        Role role = roleMapper.selectOne(new LambdaQueryWrapper<Role>().eq(Role::getCode, roleCode));
        if (role == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "角色不存在");
        }
        UserRole userRole = new UserRole();
        userRole.setUserId(userId);
        userRole.setRoleId(role.getId());
        userRoleMapper.insert(userRole);
    }

    private UserVO toVO(User user) {
        UserVO vo = userConvert.toVO(user);
        vo.setRoles(userMapper.selectRoleCodesByUserId(user.getId()));
        return vo;
    }
}
