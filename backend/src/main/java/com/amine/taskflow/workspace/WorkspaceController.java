package com.amine.taskflow.workspace;

import com.amine.taskflow.common.security.CurrentUserId;
import com.amine.taskflow.common.web.PageResponse;
import com.amine.taskflow.member.MemberService;
import com.amine.taskflow.workspace.dto.TransferOwnershipRequest;
import com.amine.taskflow.workspace.dto.WorkspaceRequest;
import com.amine.taskflow.workspace.dto.WorkspaceResponse;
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
@RequestMapping("/api/workspaces")
@RequiredArgsConstructor
@Tag(name = "Workspaces")
public class WorkspaceController {

    private final WorkspaceService workspaceService;
    private final MemberService memberService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a workspace; the creator owns it")
    public WorkspaceResponse create(@CurrentUserId Long userId, @Valid @RequestBody WorkspaceRequest request) {
        return workspaceService.create(userId, request.name());
    }

    @GetMapping
    @Operation(summary = "My workspaces (sort: name, createdAt)")
    public PageResponse<WorkspaceResponse> listMine(@CurrentUserId Long userId,
            @ParameterObject Pageable pageable) {
        return workspaceService.listMine(userId, pageable);
    }

    @GetMapping("/{workspaceId}")
    public WorkspaceResponse get(@CurrentUserId Long userId, @PathVariable Long workspaceId) {
        return workspaceService.get(workspaceId, userId);
    }

    @PatchMapping("/{workspaceId}")
    @Operation(summary = "Rename a workspace (owners)")
    public WorkspaceResponse rename(@CurrentUserId Long userId, @PathVariable Long workspaceId,
            @Valid @RequestBody WorkspaceRequest request) {
        return workspaceService.rename(workspaceId, userId, request.name());
    }

    @DeleteMapping("/{workspaceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a workspace and everything in it (owners)")
    public void delete(@CurrentUserId Long userId, @PathVariable Long workspaceId) {
        workspaceService.delete(workspaceId, userId);
    }

    @PostMapping("/{workspaceId}/transfer")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Hand the ownership over to another member (owners)")
    public void transfer(@CurrentUserId Long userId, @PathVariable Long workspaceId,
            @Valid @RequestBody TransferOwnershipRequest request) {
        memberService.transferOwnership(workspaceId, userId, request.userId());
    }
}
