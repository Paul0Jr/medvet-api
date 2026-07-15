package com.medvet.shared.service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class CacheVersionService implements ICacheVersionService {

    private final Map<String, LocalDateTime> versions = new ConcurrentHashMap<>();

    @Override
    public LocalDateTime getVersion(String catalogName) {
        return versions.computeIfAbsent(catalogName, k -> LocalDateTime.now());
    }

    @Override
    public void updateVersion(String catalogName) {
        versions.put(catalogName, LocalDateTime.now());
    }
}
