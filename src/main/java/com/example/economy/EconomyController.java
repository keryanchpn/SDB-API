package com.example.economy;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/economy")
public class EconomyController {

    private final EconomyService economyService;

    public EconomyController(EconomyService economyService) {
        this.economyService = economyService;
    }

    @GetMapping("/{username}")
    @PreAuthorize("hasRole('ADMIN') or #username == authentication.name")
    public WalletView getWallet(@PathVariable String username) {
        return economyService.getWallet(username);
    }

    @PostMapping("/{username}/transactions")
    @PreAuthorize("hasRole('ADMIN')")
    public WalletView applyTransaction(@PathVariable String username,
                                       @Valid @RequestBody TransactionRequest request) {
        return economyService.applyTransaction(username, request);
    }
}
