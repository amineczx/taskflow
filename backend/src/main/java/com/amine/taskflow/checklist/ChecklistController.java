package com.amine.taskflow.checklist;

import com.amine.taskflow.checklist.dto.ChecklistItemResponse;
import com.amine.taskflow.checklist.dto.CreateChecklistItemRequest;
import com.amine.taskflow.checklist.dto.UpdateChecklistItemRequest;
import com.amine.taskflow.common.security.CurrentUserId;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Checklists")
public class ChecklistController {

    private final ChecklistService checklistService;

    @PostMapping("/cards/{cardId}/checklist")
    @ResponseStatus(HttpStatus.CREATED)
    public ChecklistItemResponse add(@CurrentUserId Long userId, @PathVariable Long cardId,
            @Valid @RequestBody CreateChecklistItemRequest request) {
        return checklistService.add(cardId, userId, request.text());
    }

    @PatchMapping("/checklist/{itemId}")
    public ChecklistItemResponse update(@CurrentUserId Long userId, @PathVariable Long itemId,
            @Valid @RequestBody UpdateChecklistItemRequest request) {
        return checklistService.update(itemId, userId, request);
    }

    @DeleteMapping("/checklist/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@CurrentUserId Long userId, @PathVariable Long itemId) {
        checklistService.remove(itemId, userId);
    }
}
