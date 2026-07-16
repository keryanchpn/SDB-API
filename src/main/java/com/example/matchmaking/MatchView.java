package com.example.matchmaking;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record MatchView(UUID id, String mode, List<String> players, Instant createdAt, String status) {
}
