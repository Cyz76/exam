package com.exam.system.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.exam.system.entity.Role;
import com.exam.system.entity.User;
import com.exam.system.entity.UserRole;
import com.exam.system.enums.RoleCode;
import com.exam.system.mapper.RoleMapper;
import com.exam.system.mapper.UserMapper;
import com.exam.system.mapper.UserRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private static final String DEFAULT_PASSWORD = "Exam@123456";

    private final RoleMapper roleMapper;
    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        ensureRoles();
        ensureUser(1L, "admin", "系统管理员", RoleCode.ADMIN.name());
        ensureUser(2L, "teacher", "演示教师", RoleCode.TEACHER.name());
        ensureUser(3L, "student", "演示学生", RoleCode.STUDENT.name());
    }

    private void ensureRoles() {
        Map<String, String> roleNames = Map.of(
                RoleCode.ADMIN.name(), "管理员",
                RoleCode.TEACHER.name(), "教师",
                RoleCode.STUDENT.name(), "学生"
        );
        roleNames.forEach((code, name) -> {
            Long count = roleMapper.selectCount(new LambdaQueryWrapper<Role>().eq(Role::getCode, code));
            if (count == 0) {
                Role role = new Role();
                role.setCode(code);
                role.setName(name);
                roleMapper.insert(role);
            }
        });
    }

    private void ensureUser(Long id, String username, String nickname, String roleCode) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (user == null) {
            user = new User();
            user.setId(id);
            user.setUsername(username);
            user.setNickname(nickname);
            user.setPasswordHash(passwordEncoder.encode(DEFAULT_PASSWORD));
            user.setStatus(1);
            userMapper.insert(user);
        }
        Role role = roleMapper.selectOne(new LambdaQueryWrapper<Role>().eq(Role::getCode, roleCode));
        if (role != null) {
            Long count = userRoleMapper.selectCount(new LambdaQueryWrapper<UserRole>()
                    .eq(UserRole::getUserId, user.getId())
                    .eq(UserRole::getRoleId, role.getId()));
            if (count == 0) {
                UserRole userRole = new UserRole();
                userRole.setUserId(user.getId());
                userRole.setRoleId(role.getId());
                userRoleMapper.insert(userRole);
            }
        }
    }
}
