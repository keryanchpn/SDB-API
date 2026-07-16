package com.example.api;

import com.example.admin.AdminService;
import com.example.fake.service.PlayerPool;
import com.example.matchmaking.MatchmakingService;
import com.example.matchmaking.QueueRequest;
import com.example.player.PlayerService;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class MatchmakingServiceTest {

    @Test
    void twoPlayersInSameModeCreateAMatch() {
        PlayerPool pool = new PlayerPool();
        AdminService adminService = new AdminService(pool);
        PlayerService playerService = new PlayerService(pool, adminService);
        AtomicReference<Object> publishedEvent = new AtomicReference<>();
        ApplicationEventPublisher publisher = publishedEvent::set;
        MatchmakingService matchmaking = new MatchmakingService(playerService, adminService, publisher);

        var first = matchmaking.join(new QueueRequest("ShadowWolf0", "ranked"));
        var second = matchmaking.join(new QueueRequest("DarkHawk1", "ranked"));

        assertThat(first.match()).isNull();
        assertThat(second.match()).isNotNull();
        assertThat(second.match().players()).containsExactly("ShadowWolf0", "DarkHawk1");
        assertThat(publishedEvent.get()).isInstanceOf(com.example.matchmaking.MatchCreatedEvent.class);
    }
}
