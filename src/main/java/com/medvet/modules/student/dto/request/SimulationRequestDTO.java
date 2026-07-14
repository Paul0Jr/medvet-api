package com.medvet.modules.student.dto.request;

import java.util.List;

public record SimulationRequestDTO(
    List<Long> selectedSubjectIds,
    Boolean distributeOptatives
) {}
