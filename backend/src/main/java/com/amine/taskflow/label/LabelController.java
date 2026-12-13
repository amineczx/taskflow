package com.amine.taskflow.label;

import com.amine.taskflow.common.security.CurrentUserId;
import com.amine.taskflow.label.dto.LabelRequest;
import com.amine.taskflow.label.dto.LabelResponse;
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
@Tag(name = "Labels")
public class LabelController {

    private final LabelService labelService;

    @PostMapping("/boards/{boardId}/labels")
    @ResponseStatus(HttpStatus.CREATED)
    public LabelResponse create(@CurrentUserId Long userId, @PathVariable Long boardId,
            @Valid @RequestBody LabelRequest request) {
        return labelService.create(boardId, userId, request);
    }

    @PatchMapping("/labels/{labelId}")
    public LabelResponse update(@CurrentUserId Long userId, @PathVariable Long labelId,
            @Valid @RequestBody LabelRequest request) {
        return labelService.update(labelId, userId, request);
    }

    @DeleteMapping("/labels/{labelId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUserId Long userId, @PathVariable Long labelId) {
        labelService.delete(labelId, userId);
    }
}
