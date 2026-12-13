package com.amine.taskflow.activity;

import com.amine.taskflow.user.User;
import com.amine.taskflow.user.dto.UserSummary;
import org.mapstruct.Mapper;

@Mapper
public interface ActivityMapper {

    ActivityResponse toResponse(Activity activity);

    UserSummary toSummary(User user);
}
