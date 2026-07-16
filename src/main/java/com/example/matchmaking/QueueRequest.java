package com.example.matchmaking;

import jakarta.validation.constraints.NotBlank;

public record QueueRequest(
        @NotBlank(message = "Le username est obligatoire") String username,
        @NotBlank(message = "Le mode est obligatoire") String mode) {
}
