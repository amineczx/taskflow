package com.amine.taskflow.label;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LabelRepository extends JpaRepository<Label, Long> {

    List<Label> findByBoardIdOrderByName(Long boardId);

    Optional<Label> findByBoardIdAndNameIgnoreCase(Long boardId, String name);

    long countByBoardId(Long boardId);
}
