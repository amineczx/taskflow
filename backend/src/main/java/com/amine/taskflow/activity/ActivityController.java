package com.amine.taskflow.activity;

import com.amine.taskflow.board.BoardAccess;
import com.amine.taskflow.card.CardAccess;
import com.amine.taskflow.common.security.CurrentUserId;
import com.amine.taskflow.common.web.PageResponse;
import com.amine.taskflow.member.Role;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Activity")
public class ActivityController {

    private final ActivityRepository activities;
    private final ActivityMapper mapper;
    private final BoardAccess boardAccess;
    private final CardAccess cardAccess;

    @GetMapping("/boards/{boardId}/activities")
    @Operation(summary = "History of a board, latest first")
    @Transactional(readOnly = true)
    public PageResponse<ActivityResponse> ofBoard(@CurrentUserId Long userId, @PathVariable Long boardId,
            @ParameterObject Pageable pageable) {
        boardAccess.require(boardId, userId, Role.VIEWER);
        return PageResponse.of(activities.findByBoardId(boardId, latestFirst(pageable)), mapper::toResponse);
    }

    @GetMapping("/cards/{cardId}/activities")
    @Operation(summary = "History of a card, latest first")
    @Transactional(readOnly = true)
    public PageResponse<ActivityResponse> ofCard(@CurrentUserId Long userId, @PathVariable Long cardId,
            @ParameterObject Pageable pageable) {
        cardAccess.requireReadable(cardId, userId);
        return PageResponse.of(activities.findByCardId(cardId, latestFirst(pageable)), mapper::toResponse);
    }

    // a log has one order; the id breaks ties between entries of the same instant
    private static Pageable latestFirst(Pageable pageable) {
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "createdAt", "id"));
    }
}
