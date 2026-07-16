package com.example.economy;

import java.math.BigDecimal;

public record WalletView(String username, BigDecimal balance, String currency) {
}
