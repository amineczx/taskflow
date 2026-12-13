package com.amine.taskflow.card;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface CardRepository extends JpaRepository<Card, Long> {

    List<Card> findByListIdAndArchivedFalseOrderByPosition(Long listId);

    long countByListIdAndArchivedFalse(Long listId);

    @Modifying(flushAutomatically = true)
    @Query("""
            update Card c set c.assignee = null, c.version = c.version + 1
            where c.assignee.id = :userId and c.list.id in (
                select l.id from BoardList l, Board b where l.boardId = b.id and b.workspaceId = :workspaceId)
            """)
    void unassign(Long workspaceId, Long userId);

    @EntityGraph(attributePaths = {"list", "assignee"})
    @Query("select c from Card c where c.list.boardId = :boardId and c.archived = false order by c.position, c.id")
    List<Card> findActiveByBoardId(Long boardId);
}
