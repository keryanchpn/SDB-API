package com.example.player;

import jakarta.validation.constraints.NotNull;

public record PresenceRequest(@NotNull(message = "online est obligatoire") Boolean online) {
}
