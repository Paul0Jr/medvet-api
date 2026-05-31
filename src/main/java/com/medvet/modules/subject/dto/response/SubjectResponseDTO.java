package com.medvet.modules.subject.dto.response;

import java.time.LocalDate;
import java.util.Set;

import com.medvet.modules.professor.dto.response.ProfessorMinimalDTO;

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
