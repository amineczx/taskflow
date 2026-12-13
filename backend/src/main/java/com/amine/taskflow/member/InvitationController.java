package com.amine.taskflow.member;

import com.amine.taskflow.common.security.CurrentUserId;
import com.amine.taskflow.common.web.PageResponse;
import com.amine.taskflow.member.dto.CreatedInvitationResponse;
import com.amine.taskflow.member.dto.InvitationPreview;
import com.amine.taskflow.member.dto.InvitationResponse;
import com.amine.taskflow.member.dto.InviteRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Invitations")
public class InvitationController {

    private final InvitationService invitationService;

    @PostMapping("/workspaces/{workspaceId}/invitations")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create an invitation link, valid for 7 days (admins)")
    public CreatedInvitationResponse invite(@CurrentUserId Long userId, @PathVariable Long workspaceId,
            @Valid @RequestBody InviteRequest request) {
        return invitationService.invite(workspaceId, userId, request);
    }

    @GetMapping("/workspaces/{workspaceId}/invitations")
    @Operation(summary = "Pending invitations (admins; sort: email, expiresAt, createdAt)")
    public PageResponse<InvitationResponse> list(@CurrentUserId Long userId, @PathVariable Long workspaceId,
            @ParameterObject Pageable pageable) {
        return invitationService.listPending(workspaceId, userId, pageable);
    }

    @DeleteMapping("/workspaces/{workspaceId}/invitations/{invitationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cancel an invitation (admins)")
    public void cancel(@CurrentUserId Long userId, @PathVariable Long workspaceId,
            @PathVariable Long invitationId) {
        invitationService.cancel(workspaceId, userId, invitationId);
    }

    @GetMapping("/invitations/{token}")
    @SecurityRequirements
    @Operation(summary = "What an invitation link leads to (no account needed)")
    public InvitationPreview preview(@PathVariable String token) {
        return invitationService.preview(token);
    }

    @PostMapping("/invitations/{token}/accept")
    @Operation(summary = "Join the workspace; the account email must match the invited address")
    public Map<String, Long> accept(@CurrentUserId Long userId, @PathVariable String token) {
        return Map.of("workspaceId", invitationService.accept(token, userId));
    }
}
