package com.amine.taskflow.board;

import com.amine.taskflow.board.dto.BoardDetailResponse;
import com.amine.taskflow.board.dto.BoardResponse;
import com.amine.taskflow.board.dto.CreateBoardRequest;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Boards")
public class BoardController {

    private final BoardService boardService;

    @PostMapping("/workspaces/{workspaceId}/boards")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a board (admins)")
    public BoardResponse create(@CurrentUserId Long userId, @PathVariable Long workspaceId,
            @Valid @RequestBody CreateBoardRequest request) {
        return boardService.create(workspaceId, userId, request);
    }

    @GetMapping("/workspaces/{workspaceId}/boards")
    @Operation(summary = "Boards of a workspace (sort: title, createdAt, updatedAt)")
    public PageResponse<BoardResponse> list(@CurrentUserId Long userId, @PathVariable Long workspaceId,
            @RequestParam(defaultValue = "false") boolean archived, @ParameterObject Pageable pageable) {
        return boardService.list(workspaceId, userId, archived, pageable);
    }

    @GetMapping("/boards/recent")
    @Operation(summary = "My most recently changed boards")
    public PageResponse<BoardResponse> recent(@CurrentUserId Long userId, @ParameterObject Pageable pageable) {
        return boardService.recent(userId, pageable);
    }

    @GetMapping("/boards/{boardId}")
    @Operation(summary = "A board with its lists, active cards, labels and members")
    public BoardDetailResponse detail(@CurrentUserId Long userId, @PathVariable Long boardId) {
        return boardService.detail(boardId, userId);
    }

    @PatchMapping("/boards/{boardId}")
    public BoardResponse update(@CurrentUserId Long userId, @PathVariable Long boardId,
            @Valid @RequestBody CreateBoardRequest request) {
        return boardService.update(boardId, userId, request);
    }

    @PostMapping("/boards/{boardId}/archive")
    public BoardResponse archive(@CurrentUserId Long userId, @PathVariable Long boardId) {
        return boardService.setArchived(boardId, userId, true);
    }

    @PostMapping("/boards/{boardId}/restore")
    public BoardResponse restore(@CurrentUserId Long userId, @PathVariable Long boardId) {
        return boardService.setArchived(boardId, userId, false);
    }

    @DeleteMapping("/boards/{boardId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUserId Long userId, @PathVariable Long boardId) {
        boardService.delete(boardId, userId);
    }
}
