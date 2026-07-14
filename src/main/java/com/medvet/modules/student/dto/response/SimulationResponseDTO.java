package com.medvet.modules.student.dto.response;

import java.util.List;

public record SimulationResponseDTO(
    List<SimulatedSemesterDTO> semesters,
    String estimatedCompletionSemester
) {}
