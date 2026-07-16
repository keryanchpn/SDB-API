package com.example.economy;

import com.example.common.BusinessRuleException;
import com.example.fake.service.PlayerPool;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class EconomyService {

    private static final BigDecimal INITIAL_BALANCE = new BigDecimal("1000.00");

    private final PlayerPool pool;
    private final Map<String, BigDecimal> balances = new ConcurrentHashMap<>();

    public EconomyService(PlayerPool pool) {
        this.pool = pool;
    }

    public WalletView getWallet(String username) {
        pool.findByUsername(username).orElseThrow(() ->
                new com.example.common.ResourceNotFoundException("Joueur", username));
        return new WalletView(username, balances.computeIfAbsent(username, ignored -> INITIAL_BALANCE), "COIN");
    }

    public synchronized WalletView applyTransaction(String username, TransactionRequest request) {
        WalletView current = getWallet(username);
        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal next = "CREDIT".equals(request.type())
                ? current.balance().add(amount)
                : current.balance().subtract(amount);
        if (next.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessRuleException("Solde insuffisant");
        }
        balances.put(username, next);
        return new WalletView(username, next, current.currency());
    }
}
