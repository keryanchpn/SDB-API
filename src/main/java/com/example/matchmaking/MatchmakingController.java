package com.example.matchmaking;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/matchmaking")
public class MatchmakingController {

    private final MatchmakingService matchmakingService;

    public MatchmakingController(MatchmakingService matchmakingService) {
        this.matchmakingService = matchmakingService;
    }

    @PostMapping("/queue")
    @PreAuthorize("hasRole('ADMIN') or #request.username == authentication.name")
    public QueueResult join(@Valid @RequestBody QueueRequest request) {
        return matchmakingService.join(request);
    }

    @DeleteMapping("/queue/{username}")
    @PreAuthorize("hasRole('ADMIN') or #username == authentication.name")
    public ResponseEntity<Void> leave(@PathVariable String username) {
        matchmakingService.leave(username);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/queue/{mode}")
    public List<String> queuedPlayers(@PathVariable String mode) {
        return matchmakingService.queuedPlayers(mode);
    }
}
