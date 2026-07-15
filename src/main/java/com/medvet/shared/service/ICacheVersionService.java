package com.medvet.shared.service;

import java.time.LocalDateTime;

public interface ICacheVersionService {
    LocalDateTime getVersion(String catalogName);
    void updateVersion(String catalogName);
}
