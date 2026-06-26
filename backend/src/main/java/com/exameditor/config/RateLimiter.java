package com.exameditor.config;

import org.springframework.stereotype.Component;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimiter {

    private final ConcurrentHashMap<String, Long> lastSubmitTime = new ConcurrentHashMap<>();
    private static final long SUBMIT_COOLDOWN_MS = 3000; // 3 seconds between submissions

    public boolean isAllowed(String key) {
        Long lastTime = lastSubmitTime.get(key);
        long now = System.currentTimeMillis();
        if (lastTime != null && (now - lastTime) < SUBMIT_COOLDOWN_MS) {
            return false;
        }
        lastSubmitTime.put(key, now);
        return true;
    }
}
