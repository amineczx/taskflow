package com.amine.taskflow.comment;

import com.amine.taskflow.comment.dto.CommentResponse;
import com.amine.taskflow.user.User;
import com.amine.taskflow.user.dto.UserSummary;
import org.mapstruct.Mapper;

@Mapper
public interface CommentMapper {

    CommentResponse toResponse(Comment comment);

    UserSummary toSummary(User user);
}
