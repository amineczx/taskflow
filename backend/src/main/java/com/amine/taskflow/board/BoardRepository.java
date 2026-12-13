package com.amine.taskflow.board;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface BoardRepository extends JpaRepository<Board, Long> {

    Page<Board> findByWorkspaceIdAndArchived(Long workspaceId, boolean archived, Pageable pageable);

    /** The boards of every workspace the user belongs to, last changed first. */
    @Query("""
            select b from Board b
            where b.archived = false
              and b.workspaceId in (select m.workspace.id from WorkspaceMember m where m.user.id = :userId)
            order by b.updatedAt desc, b.id desc
            """)
    Page<Board> findRecent(Long userId, Pageable pageable);

    /** Serialises the changes to the order of the lists of a board. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Board b where b.id = :id")
    Optional<Board> lockById(Long id);

    @Modifying
    @Query("update Board b set b.updatedAt = :now where b.id = :id")
    void touch(Long id, Instant now);
}
