package com.example.player;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/players")
public class PlayerController {

    private final PlayerService playerService;

    public PlayerController(PlayerService playerService) {
        this.playerService = playerService;
    }

    @GetMapping
    public List<PlayerView> findAll() {
        return playerService.findAll();
    }

    @GetMapping("/{username}")
    public PlayerView findByUsername(@PathVariable String username) {
        return playerService.findByUsername(username);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or #request.username == authentication.name")
    @ResponseStatus(HttpStatus.CREATED)
    public PlayerView register(@Valid @RequestBody PlayerRegistrationRequest request) {
        return playerService.register(request);
    }

    @PostMapping("/{username}/presence")
    @PreAuthorize("hasRole('ADMIN') or #username == authentication.name")
    public PlayerView updatePresence(@PathVariable String username,
                                     @Valid @RequestBody PresenceRequest request) {
        return playerService.updatePresence(username, request.online());
    }
}
