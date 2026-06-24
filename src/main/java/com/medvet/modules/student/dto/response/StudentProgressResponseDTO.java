package com.medvet.modules.student.dto.response;

import com.medvet.modules.student.domain.entity.EnrollmentStatus;

public record StudentProgressResponseDTO(
        Long id,
        Long subjectId,
        String subjectName,
        Integer subjectCode,
        EnrollmentStatus status
) {}
