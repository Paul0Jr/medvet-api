package com.medvet.modules.student.dto.request;

import com.medvet.modules.student.domain.entity.EnrollmentStatus;
import jakarta.validation.constraints.NotNull;

public record StudentProgressRequestDTO(
        @NotNull(message = "O ID da disciplina é obrigatório")
        Long subjectId,

        @NotNull(message = "O status da matrícula é obrigatório")
        EnrollmentStatus status
) {}
