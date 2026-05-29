package com.medvet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record StudentRequestDTO(
    @NotBlank(message = "Nome obrigatório")
    String name,

    @NotNull(message = "Código obrigatório")
    Integer code
) {}
