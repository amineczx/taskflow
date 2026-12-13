package com.amine.taskflow.member;

import com.amine.taskflow.common.exception.ApiException;
import com.amine.taskflow.common.web.PageResponse;
import com.amine.taskflow.common.web.SortWhitelist;
import com.amine.taskflow.member.dto.MemberResponse;
import com.amine.taskflow.user.AccountDeletionEvent;
import com.amine.taskflow.workspace.WorkspaceRepository;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class MemberService {

    private static final SortWhitelist SORT = new SortWhitelist(
            Map.of("username", "user.username", "role", "role", "joinedAt", "joinedAt"),
            Sort.by("joinedAt"));

    private final WorkspaceMemberRepository members;
    private final WorkspaceRepository workspaces;
    private final WorkspaceAccess access;
    private final MemberMapper mapper;
    private final ApplicationEventPublisher events;

    @Transactional(readOnly = true)
    public PageResponse<MemberResponse> list(Long workspaceId, Long userId, Pageable pageable) {
        access.require(workspaceId, userId, Role.VIEWER);
        return PageResponse.of(members.findByWorkspaceId(workspaceId, SORT.apply(pageable)), mapper::toResponse);
    }

    public MemberResponse changeRole(Long workspaceId, Long actorId, Long memberUserId, Role role) {
        lock(workspaceId);
        access.require(workspaceId, actorId, Role.OWNER);
        WorkspaceMember member = find(workspaceId, memberUserId);
        if (member.getRole() == Role.OWNER && role != Role.OWNER) {
            keepAnOwner(workspaceId);
        }
        member.setRole(role);
        return mapper.toResponse(member);
    }

    /** An owner removes anyone; every member may remove themselves, that is, leave. */
    public void remove(Long workspaceId, Long actorId, Long memberUserId) {
        lock(workspaceId);
        access.require(workspaceId, actorId, actorId.equals(memberUserId) ? Role.VIEWER : Role.OWNER);
        WorkspaceMember member = find(workspaceId, memberUserId);
        if (member.getRole() == Role.OWNER) {
            keepAnOwner(workspaceId);
        }
        members.delete(member);
        events.publishEvent(new MemberRemovedEvent(workspaceId, memberUserId));
    }

    /** The caller hands the workspace over to another member and stays as an administrator. */
    public void transferOwnership(Long workspaceId, Long actorId, Long newOwnerId) {
        lock(workspaceId);
        WorkspaceMember current = access.require(workspaceId, actorId, Role.OWNER);
        if (actorId.equals(newOwnerId)) {
            throw ApiException.badRequest("Vous êtes déjà propriétaire");
        }
        find(workspaceId, newOwnerId).setRole(Role.OWNER);
        current.setRole(Role.ADMIN);
    }

    /**
     * Before an account disappears: a workspace it is the only member of goes with it, and one that
     * would be left without any owner blocks the deletion.
     */
    @EventListener
    void onAccountDeletion(AccountDeletionEvent event) {
        for (WorkspaceMember owned : members.findByUserIdAndRole(event.userId(), Role.OWNER)) {
            Long workspaceId = owned.getWorkspace().getId();
            lock(workspaceId);
            if (members.countByWorkspaceId(workspaceId) == 1) {
                workspaces.delete(owned.getWorkspace());
            } else if (members.countByWorkspaceIdAndRole(workspaceId, Role.OWNER) == 1) {
                throw ApiException.conflict("Transférez d'abord la propriété de l'espace « "
                        + owned.getWorkspace().getName() + " »");
            }
        }
    }

    // serialises the membership changes of a workspace, so two owners cannot both leave at once
    private void lock(Long workspaceId) {
        workspaces.lockById(workspaceId);
    }

    private WorkspaceMember find(Long workspaceId, Long userId) {
        return members.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> ApiException.notFound("Membre introuvable"));
    }

    private void keepAnOwner(Long workspaceId) {
        if (members.countByWorkspaceIdAndRole(workspaceId, Role.OWNER) == 1) {
            throw ApiException.conflict("Le dernier propriétaire ne peut pas quitter l'espace ni changer de rôle");
        }
    }
}
