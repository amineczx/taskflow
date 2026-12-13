package com.amine.taskflow.user;

import com.amine.taskflow.user.dto.UserResponse;
import org.mapstruct.Mapper;

@Mapper
public interface UserMapper {

    UserResponse toResponse(User user);
}
