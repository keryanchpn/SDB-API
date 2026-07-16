package com.example.metrics;

import com.example.matchmaking.MatchCreatedEvent;
import com.example.matchmaking.MatchmakingService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class BusinessEventMetrics {

    private final Counter matchesCreated;

    public BusinessEventMetrics(MeterRegistry registry, MatchmakingService matchmakingService) {
        this.matchesCreated = Counter.builder("matchmaking.matches.created")
                .description("Nombre de matchs créés par le matchmaking")
                .register(registry);
        Gauge.builder("matchmaking.queue.size", matchmakingService, MatchmakingService::totalQueueSize)
                .description("Nombre de joueurs en attente de matchmaking")
                .register(registry);
    }

    @EventListener
    public void onMatchCreated(MatchCreatedEvent ignored) {
        matchesCreated.increment();
    }
}
