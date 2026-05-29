package com.medvet.dto;

import java.time.LocalDate;

public record StudentResponseDTO(
        Long id,

        String name,

        String email,

        LocalDate created_at
    ) {}
