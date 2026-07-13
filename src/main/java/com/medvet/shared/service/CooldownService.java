package com.medvet.shared.service;

import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class CooldownService {
    private final ConcurrentHashMap<String, LocalDateTime> cooldowns = new ConcurrentHashMap<>();

    public boolean isBlocked(String email) {
        LocalDateTime nextAllowed = cooldowns.get(email);
        if (nextAllowed == null) {
            return false;
        }
        if (LocalDateTime.now().isAfter(nextAllowed)) {
            cooldowns.remove(email);
            return false;
        }
        return true;
    }

    public void addCooldown(String email, int seconds) {
        cooldowns.put(email, LocalDateTime.now().plusSeconds(seconds));
    }
    
    public long getRemainingSeconds(String email) {
        LocalDateTime nextAllowed = cooldowns.get(email);
        if (nextAllowed == null) {
            return 0;
        }
        long diff = java.time.Duration.between(LocalDateTime.now(), nextAllowed).toSeconds();
        return Math.max(0, diff);
    }
}
