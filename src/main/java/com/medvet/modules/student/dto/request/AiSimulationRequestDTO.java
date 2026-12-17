package com.medvet.modules.student.dto.request;

import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record AiSimulationRequestDTO(
    @Min(value = 12, message = "A meta mínima de créditos por semestre é 12.")
    @Max(value = 36, message = "A meta máxima de créditos por semestre é 36.")
    Integer targetCreditsPerSemester,

    Boolean distributeOptatives,

    List<Long> pinnedFirstSemesterSubjectIds,

    @Size(max = 500, message = "As preferências devem ter no máximo 500 caracteres.")
    String preferencesText
) {}
