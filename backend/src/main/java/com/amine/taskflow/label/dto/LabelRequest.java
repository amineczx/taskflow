package com.amine.taskflow.label.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LabelRequest(@NotBlank @Size(max = 40) String name,
        @NotBlank @Pattern(regexp = "#[0-9A-Fa-f]{6}", message = "doit être une couleur #RRGGBB") String color) {
}
