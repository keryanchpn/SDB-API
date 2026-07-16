package com.example.community;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ModerationRequest(
        @NotBlank(message = "Le statut est obligatoire")
        @Pattern(regexp = "PUBLISHED|REJECTED", message = "Le statut doit être PUBLISHED ou REJECTED")
        String status) {
}
