package com.amine.taskflow.comment;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    @EntityGraph(attributePaths = "author")
    Page<Comment> findByCardId(Long cardId, Pageable pageable);

    @Query("select c.cardId as cardId, count(c) as total from Comment c where c.cardId in :cardIds group by c.cardId")
    List<CommentCount> countByCardIds(List<Long> cardIds);

    interface CommentCount {
        Long getCardId();

        long getTotal();
    }
}
