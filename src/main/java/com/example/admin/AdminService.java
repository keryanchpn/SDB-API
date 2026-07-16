package com.example.admin;

import com.example.common.ResourceNotFoundException;
import com.example.fake.service.PlayerPool;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AdminService {

    private final PlayerPool pool;
    private final Set<String> bannedPlayers = ConcurrentHashMap.newKeySet();

    public AdminService(PlayerPool pool) {
        this.pool = pool;
    }

    public void ban(String username) {
        ensurePlayer(username);
        bannedPlayers.add(username.toLowerCase());
    }

    public void unban(String username) {
        ensurePlayer(username);
        bannedPlayers.remove(username.toLowerCase());
    }

    public boolean isBanned(String username) {
        return bannedPlayers.contains(username.toLowerCase());
    }

    private void ensurePlayer(String username) {
        pool.findByUsername(username).orElseThrow(() ->
                new ResourceNotFoundException("Joueur", username));
    }
}
