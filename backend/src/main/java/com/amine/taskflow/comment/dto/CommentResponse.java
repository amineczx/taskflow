package com.amine.taskflow.comment.dto;

import com.amine.taskflow.user.dto.UserSummary;
import java.time.Instant;

/** {@code author} is null once the account has been deleted. */
public record CommentResponse(Long id, UserSummary author, String content, Instant createdAt, Instant editedAt) {
}
