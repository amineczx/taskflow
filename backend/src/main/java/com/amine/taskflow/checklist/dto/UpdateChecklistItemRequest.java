package com.amine.taskflow.checklist.dto;

import jakarta.validation.constraints.Size;

/** Only the fields present are changed. */
public record UpdateChecklistItemRequest(@Size(min = 1, max = 200) String text, Boolean done) {
}
