package com.medvet.modules.professor.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ProfessorRequestDTO(
    @NotNull(message = "Código obrigatório")
    Integer code,

    @NotBlank(message = "Nome obrigatório")
    String name
) {}
