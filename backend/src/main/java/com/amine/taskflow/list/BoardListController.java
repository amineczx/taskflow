package com.amine.taskflow.list;

import com.amine.taskflow.common.security.CurrentUserId;
import com.amine.taskflow.list.dto.ListRequest;
import com.amine.taskflow.list.dto.ListResponse;
import com.amine.taskflow.list.dto.MoveListRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Lists")
public class BoardListController {

    private final BoardListService listService;

    @PostMapping("/boards/{boardId}/lists")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a list at the end of the board (admins)")
    public ListResponse create(@CurrentUserId Long userId, @PathVariable Long boardId,
            @Valid @RequestBody ListRequest request) {
        return listService.create(boardId, userId, request.title());
    }

    @PatchMapping("/lists/{listId}")
    public ListResponse rename(@CurrentUserId Long userId, @PathVariable Long listId,
            @Valid @RequestBody ListRequest request) {
        return listService.rename(listId, userId, request.title());
    }

    @PutMapping("/lists/{listId}/position")
    @Operation(summary = "Reorder a list")
    public ListResponse move(@CurrentUserId Long userId, @PathVariable Long listId,
            @RequestBody MoveListRequest request) {
        return listService.move(listId, userId, request.afterListId());
    }

    @DeleteMapping("/lists/{listId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a list and its cards")
    public void delete(@CurrentUserId Long userId, @PathVariable Long listId) {
        listService.delete(listId, userId);
    }
}
