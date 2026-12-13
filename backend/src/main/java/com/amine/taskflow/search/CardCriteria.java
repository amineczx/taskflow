package com.amine.taskflow.search;

public record CardCriteria(String text, Long assigneeId, Long labelId, DueFilter due, boolean archived) {
}
