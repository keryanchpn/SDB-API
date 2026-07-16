package com.example.player;

public record PlayerView(
        String username,
        String subscription,
        int elo,
        int level,
        double winRate,
        int gamesPlayed,
        boolean online,
        boolean banned) {
}
