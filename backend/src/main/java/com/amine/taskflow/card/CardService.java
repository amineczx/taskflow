package com.amine.taskflow.card;

import com.amine.taskflow.board.BoardAccess;
import com.amine.taskflow.card.dto.CardDetail;
import com.amine.taskflow.card.dto.CardSummary;
import com.amine.taskflow.card.dto.MoveCardRequest;
import com.amine.taskflow.card.dto.UpdateCardRequest;
import com.amine.taskflow.checklist.ChecklistItemRepository;
import com.amine.taskflow.common.event.BoardEvent;
import com.amine.taskflow.common.event.BoardEventType;
import com.amine.taskflow.common.exception.ApiException;
import com.amine.taskflow.common.position.Positions;
import com.amine.taskflow.label.Label;
import com.amine.taskflow.label.LabelRepository;
import com.amine.taskflow.list.BoardList;
import com.amine.taskflow.list.BoardListRepository;
import com.amine.taskflow.member.Role;
import com.amine.taskflow.member.WorkspaceMemberRepository;
import com.amine.taskflow.user.User;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class CardService {

    // bounds the size of a board snapshot
    private static final int MAX_CARDS_PER_LIST = 500;

    private final CardRepository cards;
    private final CardAccess cardAccess;
    private final CardMapper mapper;
    private final CardQueryService queries;
    private final BoardListRepository lists;
    private final BoardAccess boardAccess;
    private final LabelRepository labels;
    private final ChecklistItemRepository checklistItems;
    private final WorkspaceMemberRepository members;
    private final ApplicationEventPublisher events;

    public CardSummary create(Long listId, Long userId, String title) {
        BoardList list = lists.lockById(listId)
                .orElseThrow(() -> ApiException.notFound("Colonne introuvable"));
        boardAccess.requireWritable(list.getBoardId(), userId, Role.MEMBER);
        List<Card> siblings = cards.findByListIdAndArchivedFalseOrderByPosition(listId);
        checkRoom(siblings.size());
        Card card = cards.saveAndFlush(new Card(list, title.strip(),
                Positions.after(siblings.isEmpty() ? null : siblings.getLast().getPosition())));
        publish(card, userId, BoardEventType.CARD_CREATED, Map.of("list", list.getTitle()));
        return queries.summarize(List.of(card)).getFirst();
    }

    @Transactional(readOnly = true)
    public CardDetail get(Long cardId, Long userId) {
        return detail(cardAccess.requireReadable(cardId, userId));
    }

    public CardDetail update(Long cardId, Long userId, UpdateCardRequest request) {
        Card card = cardAccess.requireWritable(cardId, userId);
        if (card.getVersion() != request.version()) {
            throw new CardConflictException(detail(card));
        }
        User previous = card.getAssignee();
        Long previousId = previous == null ? null : previous.getId();
        card.setTitle(request.title().strip());
        card.setDescription(request.description() == null || request.description().isBlank()
                ? null : request.description());
        card.setDueDate(request.dueDate());
        boolean reassigned = !Objects.equals(previousId, request.assigneeId());
        if (reassigned) {
            card.setAssignee(request.assigneeId() == null ? null : member(card, request.assigneeId()));
            // the new assignee has not been reminded of the due date
            card.setDueReminderSentAt(null);
        }
        // flushed now so that the response carries the new version, and a concurrent write fails here
        cards.saveAndFlush(card);
        publish(card, userId, BoardEventType.CARD_UPDATED, Map.of());
        if (reassigned && card.getAssignee() != null) {
            publish(card, userId, BoardEventType.CARD_ASSIGNED, Map.of(
                    "assigneeId", card.getAssignee().getId(), "assignee", card.getAssignee().getUsername()));
        }
        return detail(card);
    }

    /** Moves are expressed as an intention ("after that card"), so the last one simply wins. */
    public CardSummary move(Long cardId, Long userId, MoveCardRequest request) {
        Card card = cardAccess.requireWritable(cardId, userId);
        BoardList source = card.getList();
        BoardList target = lists.lockById(request.listId())
                .filter(list -> list.getBoardId().equals(source.getBoardId()))
                .orElseThrow(() -> ApiException.invalidField("listId", "n'est pas une colonne de ce tableau"));

        List<Card> siblings = new ArrayList<>(cards.findByListIdAndArchivedFalseOrderByPosition(target.getId()));
        siblings.removeIf(other -> other.getId().equals(cardId));
        if (!target.getId().equals(source.getId())) {
            checkRoom(siblings.size());
        }
        int index = 0;
        if (request.afterCardId() != null) {
            index = siblings.stream().map(Card::getId).toList().indexOf(request.afterCardId()) + 1;
            if (index == 0) {
                throw ApiException.conflict("La carte de référence a été déplacée, rechargez le tableau");
            }
        }
        card.setPosition(Positions.insertAt(siblings, index, Card::getPosition, Card::setPosition));
        card.setList(target);
        publish(card, userId, BoardEventType.CARD_MOVED,
                Map.of("from", source.getTitle(), "to", target.getTitle()));
        return queries.summarize(List.of(card)).getFirst();
    }

    public CardDetail setArchived(Long cardId, Long userId, boolean archived) {
        Card card = cardAccess.requireWritable(cardId, userId);
        if (card.isArchived() != archived) {
            if (!archived) {
                checkRoom(cards.countByListIdAndArchivedFalse(card.getList().getId()));
            }
            card.setArchived(archived);
            cards.saveAndFlush(card);
            publish(card, userId, archived ? BoardEventType.CARD_ARCHIVED : BoardEventType.CARD_RESTORED,
                    Map.of());
        }
        return detail(card);
    }

    public void delete(Long cardId, Long userId) {
        Card card = cardAccess.requireWritable(cardId, userId);
        events.publishEvent(new BoardEvent(card.getList().getBoardId(), userId, BoardEventType.CARD_DELETED, null,
                Map.of("cardId", card.getId(), "title", card.getTitle())));
        cards.delete(card);
    }

    public CardDetail addLabel(Long cardId, Long userId, Long labelId) {
        Card card = cardAccess.requireWritable(cardId, userId);
        Label label = label(card, labelId);
        if (card.getLabels().add(label)) {
            publish(card, userId, BoardEventType.CARD_LABEL_ADDED, Map.of("label", label.getName()));
        }
        return detail(card);
    }

    public CardDetail removeLabel(Long cardId, Long userId, Long labelId) {
        Card card = cardAccess.requireWritable(cardId, userId);
        Label label = label(card, labelId);
        if (card.getLabels().remove(label)) {
            publish(card, userId, BoardEventType.CARD_LABEL_REMOVED, Map.of("label", label.getName()));
        }
        return detail(card);
    }

    private CardDetail detail(Card card) {
        return mapper.toDetail(card, checklistItems.findByCardIdOrderByPosition(card.getId()));
    }

    private Label label(Card card, Long labelId) {
        return labels.findById(labelId)
                .filter(label -> label.getBoardId().equals(card.getList().getBoardId()))
                .orElseThrow(() -> ApiException.notFound("Étiquette introuvable"));
    }

    private User member(Card card, Long userId) {
        Long workspaceId = boardAccess.workspaceOf(card.getList().getBoardId());
        return members.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> ApiException.invalidField("assigneeId", "n'est pas membre de l'espace"))
                .getUser();
    }

    private static void checkRoom(long activeCards) {
        if (activeCards >= MAX_CARDS_PER_LIST) {
            throw ApiException.conflict("Une colonne est limitée à " + MAX_CARDS_PER_LIST + " cartes actives");
        }
    }

    private void publish(Card card, Long userId, BoardEventType type, Map<String, Object> extra) {
        var payload = new java.util.HashMap<String, Object>(extra);
        payload.put("title", card.getTitle());
        events.publishEvent(new BoardEvent(card.getList().getBoardId(), userId, type, card.getId(), payload));
    }
}
