package com.medvet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ProfessorRequestDTO(
    @NotNull(message = "Código obrigatório")
    Integer code,

    @NotBlank(message = "Nome obrigatório")
    String name
) {}
