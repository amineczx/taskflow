package com.amine.taskflow.board;

import com.amine.taskflow.common.event.BoardEvent;
import com.amine.taskflow.common.event.BoardEventType;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Any change inside a board brings it back to the top of the recent boards. */
@Component
@RequiredArgsConstructor
class BoardActivityListener {

    private final BoardRepository boards;
    private final Clock clock;

    @EventListener
    void onBoardEvent(BoardEvent event) {
        if (event.type() != BoardEventType.BOARD_DELETED) {
            boards.touch(event.boardId(), clock.instant());
        }
    }
}
