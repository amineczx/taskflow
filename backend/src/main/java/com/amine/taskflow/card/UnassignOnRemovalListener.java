package com.amine.taskflow.card;

import com.amine.taskflow.member.MemberRemovedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Someone who left a workspace cannot stay responsible for its cards. */
@Component
@RequiredArgsConstructor
class UnassignOnRemovalListener {

    private final CardRepository cards;

    @EventListener
    void onMemberRemoved(MemberRemovedEvent event) {
        cards.unassign(event.workspaceId(), event.userId());
    }
}
