package com.example.matchmaking;

import com.example.common.BusinessRuleException;

import java.util.Locale;

public enum GameMode {
    RANKED,
    CASUAL,
    TOURNAMENT,
    DEATHMATCH;

    public static String normalize(String value) {
        if (value == null) {
            throw new BusinessRuleException("Le mode de jeu est obligatoire");
        }
        String normalized = value.toLowerCase(Locale.ROOT);
        try {
            return valueOf(normalized.toUpperCase(Locale.ROOT)).name().toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException exception) {
            throw new BusinessRuleException("Mode de jeu inconnu : " + value);
        }
    }
}
