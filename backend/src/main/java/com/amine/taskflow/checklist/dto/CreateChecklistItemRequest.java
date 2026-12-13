package com.amine.taskflow.checklist.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateChecklistItemRequest(@NotBlank @Size(max = 200) String text) {
}
