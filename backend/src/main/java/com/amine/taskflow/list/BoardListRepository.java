package com.amine.taskflow.list;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface BoardListRepository extends JpaRepository<BoardList, Long> {

    List<BoardList> findByBoardIdOrderByPosition(Long boardId);

    /** Serialises the changes to the order of the cards of a list. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from BoardList l where l.id = :id")
    Optional<BoardList> lockById(Long id);
}
