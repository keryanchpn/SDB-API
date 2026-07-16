package com.example.leaderboard;

public record LeaderboardEntry(int rank, String username, int elo, double winRate, int gamesPlayed) {
}
