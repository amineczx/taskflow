package com.amine.taskflow.card;

import com.amine.taskflow.card.dto.CardSummary;
import com.amine.taskflow.checklist.ChecklistItemRepository;
import com.amine.taskflow.comment.CommentRepository;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Turns cards into their board representation with a fixed number of queries. No permission check. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CardQueryService {

    private final CardRepository cards;
    private final ChecklistItemRepository checklistItems;
    private final CardMapper mapper;
    private final CommentRepository commentRepository;

    public Map<Long, List<CardSummary>> activeCardsByList(Long boardId) {
        return summarize(cards.findActiveByBoardId(boardId)).stream()
                .collect(Collectors.groupingBy(CardSummary::listId));
    }

    public List<CardSummary> summarize(List<Card> found) {
        Map<Long, ChecklistItemRepository.Progress> progress = found.isEmpty() ? Map.of()
                : checklistItems.progressOf(found.stream().map(Card::getId).toList()).stream()
                        .collect(Collectors.toMap(ChecklistItemRepository.Progress::getCardId, Function.identity()));
        Map<Long, Long> comments = found.isEmpty() ? Map.of()
                : commentRepository.countByCardIds(found.stream().map(Card::getId).toList()).stream()
                        .collect(Collectors.toMap(CommentRepository.CommentCount::getCardId,
                                CommentRepository.CommentCount::getTotal));
        return found.stream()
                .map(card -> {
                    ChecklistItemRepository.Progress counts = progress.get(card.getId());
                    return mapper.toSummary(card, counts == null ? 0 : counts.getTotal(),
                            counts == null ? 0 : counts.getDone(), comments.getOrDefault(card.getId(), 0L));
                })
                .toList();
    }
}
