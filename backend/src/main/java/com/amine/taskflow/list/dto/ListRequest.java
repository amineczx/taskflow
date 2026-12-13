package com.amine.taskflow.list.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ListRequest(@NotBlank @Size(max = 120) String title) {
}
