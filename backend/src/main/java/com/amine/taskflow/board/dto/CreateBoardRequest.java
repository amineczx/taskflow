package com.amine.taskflow.board.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateBoardRequest(@NotBlank @Size(max = 120) String title,
        @NotBlank @Pattern(regexp = "#[0-9A-Fa-f]{6}", message = "doit être une couleur #RRGGBB") String color) {
}
