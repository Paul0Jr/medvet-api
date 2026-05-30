package com.medvet.dto;

import java.time.LocalDate;
import java.util.Set;

public record ProfessorResponseDTO(
    Long id,
    String name,
    String email,
    LocalDate created_at,
    Set<SubjectMinimalDTO> subjects
) {}
