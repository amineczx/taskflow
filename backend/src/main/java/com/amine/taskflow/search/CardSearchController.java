package com.amine.taskflow.search;

import com.amine.taskflow.card.dto.CardSummary;
import com.amine.taskflow.common.security.CurrentUserId;
import com.amine.taskflow.common.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Tag(name = "Search")
public class CardSearchController {

    private final CardSearchService searchService;

    @GetMapping("/api/boards/{boardId}/cards")
    @Operation(summary = "Search the cards of a board (sort: title, dueDate, createdAt, updatedAt)")
    public PageResponse<CardSummary> search(@CurrentUserId Long userId, @PathVariable Long boardId,
            @RequestParam(required = false) @Size(max = 100) String q,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(required = false) Long labelId,
            @RequestParam(required = false) DueFilter due,
            @RequestParam(defaultValue = "false") boolean archived,
            @ParameterObject Pageable pageable) {
        return searchService.search(boardId, userId, new CardCriteria(q, assigneeId, labelId, due, archived),
                pageable);
    }
}
