package com.example.matchmaking;

import java.util.List;

public record QueueResult(String mode, List<String> queuedPlayers, MatchView match) {
}
