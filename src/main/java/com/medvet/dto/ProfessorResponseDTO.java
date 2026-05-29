package com.medvet.dto;

import java.time.LocalDate;

public record ProfessorResponseDTO(Long id,
        Integer code,
        String name,
        LocalDate created_at
) {}