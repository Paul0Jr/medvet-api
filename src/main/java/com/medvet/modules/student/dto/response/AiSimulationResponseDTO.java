package com.medvet.modules.student.dto.response;

import java.util.List;
import java.util.Map;

public record AiSimulationResponseDTO(
    List<SimulatedSemesterDTO> semesters,
    String estimatedCompletionSemester,
    String overallStrategy,
    Map<String, String> semesterRationales,
    List<String> warnings,
    boolean usedFallback
) {}
