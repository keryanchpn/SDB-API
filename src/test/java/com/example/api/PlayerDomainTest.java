package com.example.api;

import com.example.fake.model.Player;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerDomainTest {

    @Test
    void eloAndWinRateAreUpdatedAfterGame() {
        Player player = new Player("player", "127.0.0.1", "FREE");

        player.applyEloResult(true, 1000);
        player.applyEloResult(false, 1000);

        assertThat(player.getGamesPlayed()).isEqualTo(2);
        assertThat(player.getWins()).isEqualTo(1);
        assertThat(player.getLosses()).isEqualTo(1);
        assertThat(player.getWinRate()).isEqualTo(0.5);
    }
}
