package com.example.leaderboard;

import com.example.fake.model.Player;
import com.example.fake.service.PlayerPool;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LeaderboardService {

    private final PlayerPool pool;

    public LeaderboardService(PlayerPool pool) {
        this.pool = pool;
    }

    public List<LeaderboardEntry> top(int requestedLimit) {
        int limit = Math.max(1, Math.min(requestedLimit, 50));
        List<Player> players = pool.getLeaderboard();
        return java.util.stream.IntStream.range(0, Math.min(limit, players.size()))
                .mapToObj(index -> {
                    Player player = players.get(index);
                    return new LeaderboardEntry(index + 1, player.getUsername(), player.getElo(),
                            player.getWinRate(), player.getGamesPlayed());
                }).toList();
    }
}
