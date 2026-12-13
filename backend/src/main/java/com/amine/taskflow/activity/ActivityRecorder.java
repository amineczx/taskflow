package com.amine.taskflow.activity;

import com.amine.taskflow.common.event.BoardEvent;
import com.amine.taskflow.common.event.BoardEventType;
import com.amine.taskflow.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** A synchronous listener: the entry is committed, or rolled back, with the change it describes. */
@Component
@RequiredArgsConstructor
class ActivityRecorder {

    private final ActivityRepository activities;
    private final UserRepository users;

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(BoardEvent event) {
        // the history of a deleted board disappears with it
        if (event.type() == BoardEventType.BOARD_DELETED) {
            return;
        }
        activities.save(new Activity(event.boardId(), event.cardId(), users.getReferenceById(event.actorId()),
                event.type(), event.payload()));
    }
}
