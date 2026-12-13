package com.amine.taskflow.card.dto;

import jakarta.validation.constraints.NotNull;

/** The destination list, and the card to place it after; a null {@code afterCardId} puts it first. */
public record MoveCardRequest(@NotNull Long listId, Long afterCardId) {
}
