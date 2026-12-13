package com.amine.taskflow.comment;

import com.amine.taskflow.comment.dto.CommentRequest;
import com.amine.taskflow.comment.dto.CommentResponse;
import com.amine.taskflow.common.security.CurrentUserId;
import com.amine.taskflow.common.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Comments")
public class CommentController {

    private final CommentService commentService;

    @GetMapping("/cards/{cardId}/comments")
    public PageResponse<CommentResponse> list(@CurrentUserId Long userId, @PathVariable Long cardId,
            @ParameterObject Pageable pageable) {
        return commentService.list(cardId, userId, pageable);
    }

    @PostMapping("/cards/{cardId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Comment a card; @username notifies that member")
    public CommentResponse add(@CurrentUserId Long userId, @PathVariable Long cardId,
            @Valid @RequestBody CommentRequest request) {
        return commentService.add(cardId, userId, request.content());
    }

    @PatchMapping("/comments/{commentId}")
    @Operation(summary = "Edit my comment")
    public CommentResponse edit(@CurrentUserId Long userId, @PathVariable Long commentId,
            @Valid @RequestBody CommentRequest request) {
        return commentService.edit(commentId, userId, request.content());
    }

    @DeleteMapping("/comments/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete my comment")
    public void delete(@CurrentUserId Long userId, @PathVariable Long commentId) {
        commentService.delete(commentId, userId);
    }
}
