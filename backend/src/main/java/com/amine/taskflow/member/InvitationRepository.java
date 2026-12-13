package com.amine.taskflow.member;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface InvitationRepository extends JpaRepository<Invitation, Long> {

    Optional<Invitation> findByTokenHash(String tokenHash);

    /** Same lookup, locking the row so that an invitation is accepted once. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Invitation i where i.tokenHash = :tokenHash")
    Optional<Invitation> lockByTokenHash(String tokenHash);

    Page<Invitation> findByWorkspaceIdAndStatus(Long workspaceId, InvitationStatus status, Pageable pageable);

    Optional<Invitation> findByIdAndWorkspaceId(Long id, Long workspaceId);

    @Modifying(flushAutomatically = true)
    @Query("""
            update Invitation i set i.status = 'EXPIRED'
            where i.workspace.id = :workspaceId and lower(i.email) = lower(:email) and i.status = 'PENDING'
            """)
    void expirePending(Long workspaceId, String email);

    @Modifying
    @Query("update Invitation i set i.status = 'EXPIRED' where i.status = 'PENDING' and i.expiresAt < :now")
    int expireOutdated(Instant now);
}
