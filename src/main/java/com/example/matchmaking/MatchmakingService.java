package com.example.matchmaking;

import com.example.admin.AdminService;
import com.example.common.BusinessRuleException;
import com.example.player.PlayerService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class MatchmakingService {

    private final Map<String, LinkedHashSet<String>> queues = new ConcurrentHashMap<>();
    private final PlayerService playerService;
    private final AdminService adminService;
    private final ApplicationEventPublisher eventPublisher;

    public MatchmakingService(PlayerService playerService,
                              AdminService adminService,
                              ApplicationEventPublisher eventPublisher) {
        this.playerService = playerService;
        this.adminService = adminService;
        this.eventPublisher = eventPublisher;
        for (GameMode mode : GameMode.values()) {
            queues.put(mode.name().toLowerCase(), new LinkedHashSet<>());
        }
    }

    public synchronized QueueResult join(QueueRequest request) {
        String mode = GameMode.normalize(request.mode());
        playerService.required(request.username());
        if (adminService.isBanned(request.username())) {
            throw new BusinessRuleException("Un joueur banni ne peut pas rejoindre une file");
        }

        LinkedHashSet<String> queue = queues.get(mode);
        queue.add(request.username());
        MatchView match = null;
        if (queue.size() >= 2) {
            List<String> players = new ArrayList<>(queue).subList(0, 2);
            queue.removeAll(players);
            match = new MatchView(UUID.randomUUID(), mode, List.copyOf(players), Instant.now(), "READY");
            eventPublisher.publishEvent(new MatchCreatedEvent(match));
        }
        return new QueueResult(mode, List.copyOf(queue), match);
    }

    public synchronized void leave(String username) {
        queues.values().forEach(queue -> queue.remove(username));
    }

    public synchronized List<String> queuedPlayers(String mode) {
        return List.copyOf(queues.get(GameMode.normalize(mode)));
    }

    public synchronized int totalQueueSize() {
        return queues.values().stream().mapToInt(java.util.Set::size).sum();
    }
}
