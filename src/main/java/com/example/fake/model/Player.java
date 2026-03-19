package com.example.fake.model;

import java.util.concurrent.atomic.AtomicInteger;

public class Player {

    private final String username;
    private final String ip;
    private final String subscription; // FREE, PREMIUM, PRO
    private final long registeredAt;   // timestamp de création

    private final AtomicInteger elo        = new AtomicInteger(1000);
    private final AtomicInteger wins       = new AtomicInteger(0);
    private final AtomicInteger losses     = new AtomicInteger(0);
    private final AtomicInteger gamesPlayed = new AtomicInteger(0);
    private final AtomicInteger playtimeSeconds = new AtomicInteger(0);
    private final AtomicInteger passwordResets  = new AtomicInteger(0);
    private final AtomicInteger loginCount      = new AtomicInteger(0);

    private volatile boolean online = false;

    public Player(String username, String ip, String subscription) {
        this.username = username;
        this.ip = ip;
        this.subscription = subscription;
        this.registeredAt = System.currentTimeMillis();
    }

    // Mise à jour ELO après une partie (formule standard)
    public void applyEloResult(boolean won, int opponentElo) {
        double expected = 1.0 / (1 + Math.pow(10, (opponentElo - elo.get()) / 400.0));
        double actual   = won ? 1.0 : 0.0;
        int delta       = (int) Math.round(32 * (actual - expected));
        int newElo      = Math.max(100, elo.get() + delta);
        elo.set(newElo);

        if (won) wins.incrementAndGet();
        else     losses.incrementAndGet();
        gamesPlayed.incrementAndGet();
    }

    public void addPlaytime(int seconds)  { playtimeSeconds.addAndGet(seconds); }
    public void incrementPasswordReset()  { passwordResets.incrementAndGet(); }
    public void incrementLogin()          { loginCount.incrementAndGet(); }
    public void setOnline(boolean online) { this.online = online; }

    public String getUsername()      { return username; }
    public String getIp()            { return ip; }
    public String getSubscription()  { return subscription; }
    public long   getRegisteredAt()  { return registeredAt; }
    public int    getElo()           { return elo.get(); }
    public int    getWins()          { return wins.get(); }
    public int    getLosses()        { return losses.get(); }
    public int    getGamesPlayed()   { return gamesPlayed.get(); }
    public int    getPlaytimeSeconds() { return playtimeSeconds.get(); }
    public int    getPasswordResets()  { return passwordResets.get(); }
    public int    getLoginCount()      { return loginCount.get(); }
    public boolean isOnline()          { return online; }

    public int getLevel() {
        // Niveau basé sur le nombre de parties jouées
        return 1 + gamesPlayed.get() / 10;
    }

    public double getWinRate() {
        int total = gamesPlayed.get();
        return total == 0 ? 0.0 : (double) wins.get() / total;
    }
}
