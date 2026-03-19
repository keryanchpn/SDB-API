package com.example.fake.service;

import com.example.fake.model.Player;
import io.micrometer.core.instrument.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Random;

@Service
public class GameSimulator {

    private static final String[] GAME_MODES = {"ranked", "casual", "tournament", "deathmatch"};

    private final PlayerPool pool;
    private final MeterRegistry registry;
    private final Random random;

    // Compteurs globaux
    private final Counter gamesPlayed;
    private final Counter registrations;
    private final Counter logins;
    private final Counter passwordResets;

    public GameSimulator(PlayerPool pool, MeterRegistry registry) {
        this.pool     = pool;
        this.registry = registry;
        this.random   = pool.getRandom();

        gamesPlayed    = Counter.builder("game.sessions.total").description("Nombre total de parties jouées").register(registry);
        registrations  = Counter.builder("players.registrations.total").description("Inscriptions cumulées").register(registry);
        logins         = Counter.builder("players.logins.total").description("Connexions cumulées").register(registry);
        passwordResets = Counter.builder("players.password_resets.total").description("Réinitialisations de mot de passe").register(registry);

        // Gauges dynamiques (lues en temps réel depuis le pool)
        Gauge.builder("players.online", pool, PlayerPool::getOnlineCount)
                .description("Joueurs actuellement connectés")
                .register(registry);

        Gauge.builder("players.total", pool, p -> p.getAll().size())
                .description("Nombre total de joueurs inscrits")
                .register(registry);

        // Leaderboard top 10 — un gauge par rang
        for (int rank = 1; rank <= 10; rank++) {
            final int r = rank;
            Gauge.builder("leaderboard.elo", pool, p -> {
                List<Player> board = p.getLeaderboard();
                return r <= board.size() ? board.get(r - 1).getElo() : 0;
            }).tag("rank", String.valueOf(r)).description("ELO du joueur au rang " + r).register(registry);
        }
    }

    // Simule 1 à 3 parties toutes les 10 secondes
    @Scheduled(fixedDelay = 10_000)
    public void simulateGames() {
        int count = 1 + random.nextInt(3);
        for (int i = 0; i < count; i++) {
            simulateOneGame();
        }
    }

    // Simule connexions / déconnexions toutes les 15 secondes
    @Scheduled(fixedDelay = 15_000)
    public void simulateLogins() {
        pool.getAll().forEach(player -> {
            boolean shouldBeOnline = random.nextDouble() < 0.4; // 40% de chance d'être connecté
            if (!player.isOnline() && shouldBeOnline) {
                player.setOnline(true);
                player.incrementLogin();
                logins.increment();
            } else if (player.isOnline() && !shouldBeOnline) {
                player.setOnline(false);
            }
        });
    }

    // Simule des événements compte (reset mdp, abonnement) toutes les 30 secondes
    @Scheduled(fixedDelay = 30_000)
    public void simulateAccountEvents() {
        // 1 à 3 resets de mot de passe aléatoires
        int resets = 1 + random.nextInt(3);
        pool.pickRandom(resets).forEach(player -> {
            player.incrementPasswordReset();
            passwordResets.increment();
        });

        // Nouvelles inscriptions simulées (1 à 2 par cycle)
        int newRegs = 1 + random.nextInt(2);
        for (int i = 0; i < newRegs; i++) {
            registrations.increment();
        }
    }

    private void simulateOneGame() {
        List<Player> participants = pool.pickRandom(2);
        if (participants.size() < 2) return;

        Player p1      = participants.get(0);
        Player p2      = participants.get(1);
        String mode    = GAME_MODES[random.nextInt(GAME_MODES.length)];
        int    duration = 120 + random.nextInt(1800); // entre 2 et 32 minutes
        int    scoreP1  = random.nextInt(100);
        int    scoreP2  = random.nextInt(100);
        boolean p1wins  = scoreP1 >= scoreP2;

        // Mise à jour état joueurs
        int eloP1 = p1.getElo();
        int eloP2 = p2.getElo();
        p1.applyEloResult(p1wins, eloP2);
        p2.applyEloResult(!p1wins, eloP1);
        p1.addPlaytime(duration);
        p2.addPlaytime(duration);

        // Publication métriques de la partie
        gamesPlayed.increment();

        registry.counter("game.score",
                "player", p1.getUsername(), "mode", mode)
                .increment(scoreP1);

        registry.counter("game.score",
                "player", p2.getUsername(), "mode", mode)
                .increment(scoreP2);

        registry.summary("game.duration.seconds", "mode", mode)
                .record(duration);

        registry.gauge("player.elo",
                List.of(Tag.of("player", p1.getUsername())), p1, Player::getElo);
        registry.gauge("player.elo",
                List.of(Tag.of("player", p2.getUsername())), p2, Player::getElo);

        registry.gauge("player.level",
                List.of(Tag.of("player", p1.getUsername())), p1, Player::getLevel);
        registry.gauge("player.level",
                List.of(Tag.of("player", p2.getUsername())), p2, Player::getLevel);

        registry.gauge("player.winrate",
                List.of(Tag.of("player", p1.getUsername())), p1, Player::getWinRate);
        registry.gauge("player.winrate",
                List.of(Tag.of("player", p2.getUsername())), p2, Player::getWinRate);
    }
}
