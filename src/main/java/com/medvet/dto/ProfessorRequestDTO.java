package com.medvet.dto;

import jakarta.validation.constraints.NotBlank;

public record ProfessorRequestDTO(
    @NotBlank(message = "Nome obrigatório")
    String name
) {}
