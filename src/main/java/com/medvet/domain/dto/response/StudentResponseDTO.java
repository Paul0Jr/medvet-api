package com.medvet.domain.dto.response;

import java.time.LocalDate;

public record StudentResponseDTO(
        Long id,
        String name,
        String email,
        LocalDate created_at
    ) {}
