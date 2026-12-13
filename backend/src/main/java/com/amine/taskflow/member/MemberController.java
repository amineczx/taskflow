package com.amine.taskflow.member;

import com.amine.taskflow.common.security.CurrentUserId;
import com.amine.taskflow.common.web.PageResponse;
import com.amine.taskflow.member.dto.ChangeRoleRequest;
import com.amine.taskflow.member.dto.MemberResponse;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/members")
@RequiredArgsConstructor
@Tag(name = "Members")
public class MemberController {

    private final MemberService memberService;

    @GetMapping
    @Operation(summary = "Members of a workspace (sort: username, role, joinedAt)")
    public PageResponse<MemberResponse> list(@CurrentUserId Long userId, @PathVariable Long workspaceId,
            @ParameterObject Pageable pageable) {
        return memberService.list(workspaceId, userId, pageable);
    }

    @PatchMapping("/{memberId}")
    @Operation(summary = "Change the role of a member (owners only)")
    public MemberResponse changeRole(@CurrentUserId Long userId, @PathVariable Long workspaceId,
            @PathVariable Long memberId, @Valid @RequestBody ChangeRoleRequest request) {
        return memberService.changeRole(workspaceId, userId, memberId, request.role());
    }

    @DeleteMapping("/{memberId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a member (owners only), or leave the workspace")
    public void remove(@CurrentUserId Long userId, @PathVariable Long workspaceId, @PathVariable Long memberId) {
        memberService.remove(workspaceId, userId, memberId);
    }
}
