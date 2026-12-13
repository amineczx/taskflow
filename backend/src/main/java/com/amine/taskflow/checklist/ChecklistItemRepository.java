package com.amine.taskflow.checklist;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ChecklistItemRepository extends JpaRepository<ChecklistItem, Long> {

    List<ChecklistItem> findByCardIdOrderByPosition(Long cardId);

    @Query("""
            select i.cardId as cardId, count(i) as total, sum(case when i.done then 1 else 0 end) as done
            from ChecklistItem i where i.cardId in :cardIds group by i.cardId
            """)
    List<Progress> progressOf(List<Long> cardIds);

    interface Progress {
        Long getCardId();

        long getTotal();

        long getDone();
    }
}
