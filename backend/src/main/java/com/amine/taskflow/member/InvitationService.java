package com.amine.taskflow.member;

import com.amine.taskflow.common.config.AppProperties;
import com.amine.taskflow.common.exception.ApiException;
import com.amine.taskflow.common.security.SecureTokens;
import com.amine.taskflow.common.web.PageResponse;
import com.amine.taskflow.common.web.SortWhitelist;
import com.amine.taskflow.member.dto.CreatedInvitationResponse;
import com.amine.taskflow.member.dto.InvitationPreview;
import com.amine.taskflow.member.dto.InvitationResponse;
import com.amine.taskflow.member.dto.InviteRequest;
import com.amine.taskflow.user.User;
import com.amine.taskflow.user.UserRepository;
import com.amine.taskflow.workspace.Workspace;
import com.amine.taskflow.workspace.WorkspaceRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class InvitationService {

    private static final SortWhitelist SORT = new SortWhitelist(
            Map.of("email", "email", "expiresAt", "expiresAt", "createdAt", "createdAt"),
            Sort.by(Sort.Direction.DESC, "createdAt"));

    private final InvitationRepository invitations;
    private final WorkspaceMemberRepository members;
    private final WorkspaceRepository workspaces;
    private final UserRepository users;
    private final WorkspaceAccess access;
    private final MemberMapper mapper;
    private final AppProperties properties;
    private final Clock clock;

    /** Inviting an address again replaces its previous link. */
    public CreatedInvitationResponse invite(Long workspaceId, Long userId, InviteRequest request) {
        access.require(workspaceId, userId, Role.ADMIN);
        if (request.role() == Role.OWNER) {
            throw ApiException.invalidField("role", "La propriété se transfère, elle ne s'invite pas");
        }
        String email = request.email().strip().toLowerCase(Locale.ROOT);
        Workspace workspace = workspaces.lockById(workspaceId)
                .orElseThrow(() -> ApiException.notFound("Ressource introuvable"));
        if (members.existsByWorkspaceIdAndUserEmailIgnoreCase(workspaceId, email)) {
            throw ApiException.conflict("email", "Cette personne est déjà membre de l'espace");
        }
        invitations.expirePending(workspaceId, email);
        String token = SecureTokens.generate();
        Instant expiresAt = clock.instant().plus(properties.invitationTtl());
        Invitation invitation = invitations.save(new Invitation(workspace, userId, email,
                SecureTokens.hash(token), request.role(), expiresAt));
        return new CreatedInvitationResponse(mapper.toResponse(invitation), token);
    }

    @Transactional(readOnly = true)
    public PageResponse<InvitationResponse> listPending(Long workspaceId, Long userId, Pageable pageable) {
        access.require(workspaceId, userId, Role.ADMIN);
        return PageResponse.of(invitations.findByWorkspaceIdAndStatus(workspaceId, InvitationStatus.PENDING,
                SORT.apply(pageable)), mapper::toResponse);
    }

    public void cancel(Long workspaceId, Long userId, Long invitationId) {
        access.require(workspaceId, userId, Role.ADMIN);
        Invitation invitation = invitations.findByIdAndWorkspaceId(invitationId, workspaceId)
                .orElseThrow(() -> ApiException.notFound("Invitation introuvable"));
        invitations.delete(invitation);
    }

    @Transactional(readOnly = true)
    public InvitationPreview preview(String token) {
        Invitation invitation = usable(invitations.findByTokenHash(SecureTokens.hash(token))
                .orElseThrow(InvitationService::unknown));
        return new InvitationPreview(invitation.getWorkspace().getName(), invitation.getEmail(),
                invitation.getRole(), invitation.getExpiresAt());
    }

    /** Returns the id of the joined workspace. */
    public Long accept(String token, Long userId) {
        Invitation invitation = usable(invitations.lockByTokenHash(SecureTokens.hash(token))
                .orElseThrow(InvitationService::unknown));
        User user = users.findById(userId)
                .orElseThrow(() -> ApiException.unauthorized("Ce compte n'existe plus"));
        // a forwarded or leaked link is useless to anyone but its recipient
        if (!user.getEmail().equalsIgnoreCase(invitation.getEmail())) {
            throw ApiException.forbidden("Cette invitation a été envoyée à une autre adresse");
        }
        Long workspaceId = invitation.getWorkspace().getId();
        if (members.findByWorkspaceIdAndUserId(workspaceId, userId).isEmpty()) {
            members.save(new WorkspaceMember(invitation.getWorkspace(), user, invitation.getRole()));
        }
        invitation.setStatus(InvitationStatus.ACCEPTED);
        return workspaceId;
    }

    @Scheduled(cron = "0 15 3 * * *")
    void expireOutdatedInvitations() {
        invitations.expireOutdated(clock.instant());
    }

    private Invitation usable(Invitation invitation) {
        if (!invitation.isUsable(clock.instant())) {
            throw ApiException.gone("Cette invitation a expiré ou a déjà été utilisée");
        }
        return invitation;
    }

    private static ApiException unknown() {
        return ApiException.notFound("Invitation introuvable");
    }
}
