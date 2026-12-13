package com.amine.taskflow.member;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface WorkspaceMemberRepository extends JpaRepository<WorkspaceMember, Long> {

    Optional<WorkspaceMember> findByWorkspaceIdAndUserId(Long workspaceId, Long userId);

    boolean existsByWorkspaceIdAndUserEmailIgnoreCase(Long workspaceId, String email);

    @EntityGraph(attributePaths = "user")
    Page<WorkspaceMember> findByWorkspaceId(Long workspaceId, Pageable pageable);

    @EntityGraph(attributePaths = "workspace")
    Page<WorkspaceMember> findByUserId(Long userId, Pageable pageable);

    @EntityGraph(attributePaths = "workspace")
    List<WorkspaceMember> findByUserIdAndRole(Long userId, Role role);

    /** {@code usernames} must be lower cased. */
    @EntityGraph(attributePaths = "user")
    @Query("""
            select m from WorkspaceMember m
            where m.workspace.id = :workspaceId and lower(m.user.username) in :usernames
            """)
    List<WorkspaceMember> findByWorkspaceIdAndUsernames(Long workspaceId, Collection<String> usernames);

    long countByWorkspaceId(Long workspaceId);

    long countByWorkspaceIdAndRole(Long workspaceId, Role role);

    @Query("""
            select m.workspace.id as workspaceId, count(m) as members
            from WorkspaceMember m where m.workspace.id in :workspaceIds group by m.workspace.id
            """)
    List<MemberCount> countByWorkspaceIds(List<Long> workspaceIds);

    interface MemberCount {
        Long getWorkspaceId();

        long getMembers();
    }
}
