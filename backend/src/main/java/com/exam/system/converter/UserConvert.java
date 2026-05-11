package com.exam.system.converter;

import com.exam.system.entity.User;
import com.exam.system.vo.UserVO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserConvert {
    UserVO toVO(User user);
}
