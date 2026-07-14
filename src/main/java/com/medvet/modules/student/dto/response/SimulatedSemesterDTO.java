package com.medvet.modules.student.dto.response;

import java.util.List;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;

public record SimulatedSemesterDTO(
    String semesterLabel,
    List<SubjectResponseDTO> subjects,
    Integer totalCredits,
    Integer totalWorkload
) {}
