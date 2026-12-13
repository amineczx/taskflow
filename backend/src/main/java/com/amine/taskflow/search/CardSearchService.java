package com.amine.taskflow.search;

import com.amine.taskflow.board.BoardAccess;
import com.amine.taskflow.card.Card;
import com.amine.taskflow.card.CardQueryService;
import com.amine.taskflow.card.CardRepository;
import com.amine.taskflow.card.dto.CardSummary;
import com.amine.taskflow.common.web.PageResponse;
import com.amine.taskflow.common.web.SortWhitelist;
import com.amine.taskflow.member.Role;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CardSearchService {

    private static final SortWhitelist SORT = new SortWhitelist(
            Map.of("title", "title", "dueDate", "dueDate", "createdAt", "createdAt", "updatedAt", "updatedAt"),
            Sort.by(Sort.Direction.DESC, "updatedAt"));

    private final CardRepository cards;
    private final CardQueryService queries;
    private final BoardAccess boardAccess;
    private final Clock clock;

    public PageResponse<CardSummary> search(Long boardId, Long userId, CardCriteria criteria, Pageable pageable) {
        boardAccess.require(boardId, userId, Role.VIEWER);
        Page<Card> page = cards.findAll(matching(boardId, criteria), SORT.apply(pageable));
        List<CardSummary> content = queries.summarize(page.getContent());
        return new PageResponse<>(content, page.getNumber(), page.getSize(), page.getTotalElements(),
                page.getTotalPages());
    }

    private Specification<Card> matching(Long boardId, CardCriteria criteria) {
        return (card, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(builder.equal(card.get("list").get("boardId"), boardId));
            predicates.add(builder.equal(card.get("archived"), criteria.archived()));
            if (criteria.text() != null && !criteria.text().isBlank()) {
                // % and _ typed by the user are ordinary characters
                String escaped = criteria.text().strip().toLowerCase(Locale.ROOT)
                        .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
                String pattern = "%" + escaped + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(card.get("title")), pattern, '\\'),
                        builder.like(builder.lower(card.get("description")), pattern, '\\')));
            }
            if (criteria.assigneeId() != null) {
                predicates.add(builder.equal(card.get("assignee").get("id"), criteria.assigneeId()));
            }
            if (criteria.labelId() != null) {
                predicates.add(builder.equal(card.join("labels").get("id"), criteria.labelId()));
            }
            if (criteria.due() != null) {
                Path<Instant> dueDate = card.get("dueDate");
                Instant now = clock.instant();
                predicates.add(switch (criteria.due()) {
                    case OVERDUE -> builder.lessThan(dueDate, now);
                    case NEXT_DAY -> builder.between(dueDate, now, now.plus(Duration.ofDays(1)));
                    case NEXT_WEEK -> builder.between(dueDate, now, now.plus(Duration.ofDays(7)));
                    case NONE -> builder.isNull(dueDate);
                });
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
