package com.medvet.modules.student.dto.response;

import java.time.LocalDate;

public record StudentResponseDTO(
        Long id,
        String name,
        String email,
        LocalDate created_at
    ) {}
