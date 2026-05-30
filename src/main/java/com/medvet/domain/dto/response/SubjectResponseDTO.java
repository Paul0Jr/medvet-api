package com.medvet.domain.dto.response;

import java.time.LocalDate;
import java.util.Set;

public record SubjectResponseDTO(
    Long id,
    Integer code,
    String name,
    Integer workload,
    String description,
    Integer semester,
    Boolean optative,
    Integer credits,
    LocalDate created_at,
    Set<ProfessorMinimalDTO> professors,
    Set<SubjectMinimalDTO> prerequisites
) {}
