package com.example.player;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PlayerRegistrationRequest(
        @NotBlank(message = "Le username est obligatoire")
        @Size(max = 40, message = "Le username ne peut pas dépasser 40 caractères")
        @Pattern(regexp = "[A-Za-z0-9_-]+", message = "Le username contient des caractères invalides")
        String username,
        @Pattern(regexp = "FREE|PREMIUM|PRO", message = "L'abonnement doit être FREE, PREMIUM ou PRO")
        String subscription) {
}
