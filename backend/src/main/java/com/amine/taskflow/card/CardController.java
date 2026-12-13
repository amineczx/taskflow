package com.amine.taskflow.card;

import com.amine.taskflow.card.dto.CardDetail;
import com.amine.taskflow.card.dto.CardSummary;
import com.amine.taskflow.card.dto.CreateCardRequest;
import com.amine.taskflow.card.dto.MoveCardRequest;
import com.amine.taskflow.card.dto.UpdateCardRequest;
import com.amine.taskflow.common.security.CurrentUserId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Cards")
public class CardController {

    private final CardService cardService;

    @PostMapping("/lists/{listId}/cards")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a card at the bottom of a list (members)")
    public CardSummary create(@CurrentUserId Long userId, @PathVariable Long listId,
            @Valid @RequestBody CreateCardRequest request) {
        return cardService.create(listId, userId, request.title());
    }

    @GetMapping("/cards/{cardId}")
    public CardDetail get(@CurrentUserId Long userId, @PathVariable Long cardId) {
        return cardService.get(cardId, userId);
    }

    @PutMapping("/cards/{cardId}")
    @Operation(summary = "Edit a card; 409 with the current state if the version is stale")
    public CardDetail update(@CurrentUserId Long userId, @PathVariable Long cardId,
            @Valid @RequestBody UpdateCardRequest request) {
        try {
            return cardService.update(cardId, userId, request);
        } catch (OptimisticLockingFailureException e) {
            // two writes read the same version at the same instant: the loser gets the winner's state
            throw new CardConflictException(cardService.get(cardId, userId));
        }
    }

    @PutMapping("/cards/{cardId}/position")
    @Operation(summary = "Move a card inside its list or to another list of the board")
    public CardSummary move(@CurrentUserId Long userId, @PathVariable Long cardId,
            @Valid @RequestBody MoveCardRequest request) {
        return cardService.move(cardId, userId, request);
    }

    @PostMapping("/cards/{cardId}/archive")
    public CardDetail archive(@CurrentUserId Long userId, @PathVariable Long cardId) {
        return cardService.setArchived(cardId, userId, true);
    }

    @PostMapping("/cards/{cardId}/restore")
    public CardDetail restore(@CurrentUserId Long userId, @PathVariable Long cardId) {
        return cardService.setArchived(cardId, userId, false);
    }

    @DeleteMapping("/cards/{cardId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUserId Long userId, @PathVariable Long cardId) {
        cardService.delete(cardId, userId);
    }

    @PutMapping("/cards/{cardId}/labels/{labelId}")
    public CardDetail addLabel(@CurrentUserId Long userId, @PathVariable Long cardId, @PathVariable Long labelId) {
        return cardService.addLabel(cardId, userId, labelId);
    }

    @DeleteMapping("/cards/{cardId}/labels/{labelId}")
    public CardDetail removeLabel(@CurrentUserId Long userId, @PathVariable Long cardId,
            @PathVariable Long labelId) {
        return cardService.removeLabel(cardId, userId, labelId);
    }
}
