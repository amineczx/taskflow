package com.amine.taskflow.member;

import com.amine.taskflow.common.exception.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The single place that answers "may this user do this in this workspace?", used by the REST
 * services and by the WebSocket subscriptions.
 */
@Service
@RequiredArgsConstructor
public class WorkspaceAccess {

    private final WorkspaceMemberRepository members;

    /**
     * Returns the membership of the user, or fails: 404 for a non member, so that the existence of a
     * workspace is not revealed, 403 for a member whose role is too low.
     */
    @Transactional(readOnly = true)
    public WorkspaceMember require(Long workspaceId, Long userId, Role minimum) {
        WorkspaceMember member = members.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> ApiException.notFound("Ressource introuvable"));
        if (!member.getRole().atLeast(minimum)) {
            throw ApiException.forbidden("Votre rôle ne permet pas cette action");
        }
        return member;
    }
}
