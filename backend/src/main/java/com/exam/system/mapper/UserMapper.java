package com.exam.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam.system.entity.User;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface UserMapper extends BaseMapper<User> {

    @Select("select r.code from roles r inner join user_role ur on ur.role_id = r.id where ur.user_id = #{userId}")
    List<String> selectRoleCodesByUserId(Long userId);
}
