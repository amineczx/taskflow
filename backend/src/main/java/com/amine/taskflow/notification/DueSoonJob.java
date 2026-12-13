package com.amine.taskflow.notification;

import com.amine.taskflow.card.Card;
import com.amine.taskflow.card.CardRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Reminds assignees, once, of the cards due within the next 24 hours. */
@Component
@RequiredArgsConstructor
public class DueSoonJob {

    private static final Duration NOTICE = Duration.ofHours(24);

    private final CardRepository cards;
    private final NotificationService notifications;
    private final Clock clock;

    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT15M")
    @Transactional
    public void run() {
        Instant now = clock.instant();
        for (Card card : cards.findDueWithoutReminder(now, now.plus(NOTICE))) {
            notifications.notify(card.getAssignee().getId(), NotificationType.DUE_SOON,
                    Map.of("boardId", card.getList().getBoardId(), "cardId", card.getId(),
                            "cardTitle", card.getTitle(), "dueDate", card.getDueDate().toString()));
            card.setDueReminderSentAt(now);
        }
    }
}
