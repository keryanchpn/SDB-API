package com.example.player;

import com.example.common.BusinessRuleException;
import com.example.common.ResourceNotFoundException;
import com.example.fake.model.Player;
import com.example.fake.service.PlayerPool;
import com.example.admin.AdminService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PlayerService {

    private final PlayerPool pool;
    private final AdminService adminService;

    public PlayerService(PlayerPool pool, AdminService adminService) {
        this.pool = pool;
        this.adminService = adminService;
    }

    public List<PlayerView> findAll() {
        return pool.getAll().stream().map(this::toView).toList();
    }

    public PlayerView findByUsername(String username) {
        return toView(required(username));
    }

    public PlayerView register(PlayerRegistrationRequest request) {
        String subscription = request.subscription() == null ? "FREE" : request.subscription();
        if (pool.findByUsername(request.username()).isPresent()) {
            throw new BusinessRuleException("Ce joueur existe déjà");
        }
        return toView(pool.addPlayer(request.username(), subscription));
    }

    public PlayerView updatePresence(String username, boolean online) {
        Player player = required(username);
        if (adminService.isBanned(username)) {
            throw new BusinessRuleException("Un joueur banni ne peut pas se connecter");
        }
        player.setOnline(online);
        if (online) {
            player.incrementLogin();
        }
        return toView(player);
    }

    public Player required(String username) {
        return pool.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Joueur", username));
    }

    private PlayerView toView(Player player) {
        return new PlayerView(player.getUsername(), player.getSubscription(), player.getElo(),
                player.getLevel(), player.getWinRate(), player.getGamesPlayed(), player.isOnline(),
                adminService.isBanned(player.getUsername()));
    }
}
