package com.medvet.domain.dto.response;

import java.time.LocalDate;
import java.util.Set;

public record ProfessorResponseDTO(
    Long id,
    Integer code,
    String name,
    LocalDate created_at,
    Set<SubjectMinimalDTO> subjects
) {}
