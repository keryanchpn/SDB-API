package com.example.fake.service;

import com.example.fake.model.Player;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

@Service
public class PlayerPool {

    private static final int POOL_SIZE = 50;
    private static final String[] SUBSCRIPTIONS = {"FREE", "FREE", "FREE", "PREMIUM", "PRO"};
    private static final String[] NAMES_PREFIX  = {"Shadow", "Dark", "Neon", "Iron", "Storm", "Blaze", "Cyber", "Ghost"};
    private static final String[] NAMES_SUFFIX  = {"Wolf", "Hawk", "Rex", "Viper", "Titan", "Nova", "Blade", "Fox"};

    private final List<Player> players = new ArrayList<>();
    private final Random random = new Random();

    public PlayerPool() {
        for (int i = 0; i < POOL_SIZE; i++) {
            String username = NAMES_PREFIX[i % NAMES_PREFIX.length] + NAMES_SUFFIX[i % NAMES_SUFFIX.length] + i;
            String ip       = "192.168." + random.nextInt(10) + "." + (random.nextInt(253) + 1);
            String sub      = SUBSCRIPTIONS[random.nextInt(SUBSCRIPTIONS.length)];
            players.add(new Player(username, ip, sub));
        }
    }

    public List<Player> getAll() {
        return players;
    }

    // Retourne N joueurs aléatoires distincts
    public List<Player> pickRandom(int count) {
        List<Player> shuffled = new ArrayList<>(players);
        java.util.Collections.shuffle(shuffled, random);
        return shuffled.subList(0, Math.min(count, shuffled.size()));
    }

    // Leaderboard trié par ELO décroissant
    public List<Player> getLeaderboard() {
        return players.stream()
                .sorted(Comparator.comparingInt(Player::getElo).reversed())
                .toList();
    }

    public int getOnlineCount() {
        return (int) players.stream().filter(Player::isOnline).count();
    }

    public Random getRandom() {
        return random;
    }
}
