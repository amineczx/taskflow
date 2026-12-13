package com.amine.taskflow.activity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActivityRepository extends JpaRepository<Activity, Long> {

    @EntityGraph(attributePaths = "actor")
    Page<Activity> findByBoardId(Long boardId, Pageable pageable);

    @EntityGraph(attributePaths = "actor")
    Page<Activity> findByCardId(Long cardId, Pageable pageable);
}
