package com.amine.taskflow.list.dto;

/** The list to place it after; null puts it first. */
public record MoveListRequest(Long afterListId) {
}
