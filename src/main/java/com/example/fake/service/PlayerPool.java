package com.example.fake.service;

import com.example.fake.model.Player;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class PlayerPool {

    private static final int POOL_SIZE = 50;
    private static final String[] SUBSCRIPTIONS = {"FREE", "FREE", "FREE", "PREMIUM", "PRO"};
    private static final String[] NAMES_PREFIX  = {"Shadow", "Dark", "Neon", "Iron", "Storm", "Blaze", "Cyber", "Ghost"};
    private static final String[] NAMES_SUFFIX  = {"Wolf", "Hawk", "Rex", "Viper", "Titan", "Nova", "Blade", "Fox"};

    private final List<Player> players = new CopyOnWriteArrayList<>();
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
        return List.copyOf(players);
    }

    public Optional<Player> findByUsername(String username) {
        return players.stream()
                .filter(player -> player.getUsername().equalsIgnoreCase(username))
                .findFirst();
    }

    public Player addPlayer(String username, String subscription) {
        if (findByUsername(username).isPresent()) {
            throw new IllegalArgumentException("Ce joueur existe déjà");
        }
        String ip = "192.168." + random.nextInt(10) + "." + (random.nextInt(253) + 1);
        Player player = new Player(username, ip, subscription);
        players.add(player);
        return player;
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
