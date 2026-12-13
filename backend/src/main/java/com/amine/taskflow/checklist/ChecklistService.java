package com.amine.taskflow.checklist;

import com.amine.taskflow.card.Card;
import com.amine.taskflow.card.CardAccess;
import com.amine.taskflow.checklist.dto.ChecklistItemResponse;
import com.amine.taskflow.checklist.dto.UpdateChecklistItemRequest;
import com.amine.taskflow.common.event.BoardEvent;
import com.amine.taskflow.common.event.BoardEventType;
import com.amine.taskflow.common.exception.ApiException;
import com.amine.taskflow.common.position.Positions;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ChecklistService {

    private static final int MAX_ITEMS = 100;

    private final ChecklistItemRepository items;
    private final CardAccess cardAccess;
    private final ChecklistItemMapper mapper;
    private final ApplicationEventPublisher events;

    public ChecklistItemResponse add(Long cardId, Long userId, String text) {
        Card card = cardAccess.requireWritable(cardId, userId);
        List<ChecklistItem> existing = items.findByCardIdOrderByPosition(cardId);
        if (existing.size() >= MAX_ITEMS) {
            throw ApiException.conflict("Une checklist est limitée à " + MAX_ITEMS + " éléments");
        }
        ChecklistItem item = items.save(new ChecklistItem(cardId, text.strip(),
                Positions.after(existing.isEmpty() ? null : existing.getLast().getPosition())));
        publish(card, userId, BoardEventType.CHECKLIST_ITEM_ADDED, item);
        return mapper.toResponse(item);
    }

    public ChecklistItemResponse update(Long itemId, Long userId, UpdateChecklistItemRequest request) {
        ChecklistItem item = find(itemId);
        Card card = cardAccess.requireWritable(item.getCardId(), userId);
        if (request.text() != null) {
            if (request.text().isBlank()) {
                throw ApiException.invalidField("text", "ne doit pas être vide");
            }
            item.setText(request.text().strip());
        }
        if (request.done() != null) {
            item.setDone(request.done());
        }
        publish(card, userId, BoardEventType.CHECKLIST_ITEM_UPDATED, item);
        return mapper.toResponse(item);
    }

    public void remove(Long itemId, Long userId) {
        ChecklistItem item = find(itemId);
        Card card = cardAccess.requireWritable(item.getCardId(), userId);
        publish(card, userId, BoardEventType.CHECKLIST_ITEM_REMOVED, item);
        items.delete(item);
    }

    private ChecklistItem find(Long itemId) {
        return items.findById(itemId).orElseThrow(() -> ApiException.notFound("Élément introuvable"));
    }

    private void publish(Card card, Long userId, BoardEventType type, ChecklistItem item) {
        events.publishEvent(new BoardEvent(card.getList().getBoardId(), userId, type, card.getId(),
                Map.of("title", card.getTitle(), "item", item.getText(), "done", item.isDone())));
    }
}
