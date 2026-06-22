package com.medvet.modules.professor.dto.response;

import java.time.LocalDate;
import java.util.Set;

import com.medvet.modules.subject.dto.response.SubjectMinimalDTO;

public record ProfessorResponseDTO(
    Long id,
    Integer code,
    String name,
    String status,
    String position,
    String email,
    LocalDate created_at,
    Set<SubjectMinimalDTO> subjects
) {}
