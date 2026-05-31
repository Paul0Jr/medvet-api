package com.medvet.modules.subject.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SubjectRequestDTO(
    @NotNull (message = "Código obrigatório")
    Integer code,

    @NotBlank(message = "Nome obrigatório")
    String name,

    @NotNull(message = "Carga horária obrigatória")
    Integer workload,

    @NotBlank(message = "Descrição obrigatória")
    String description,

    @NotNull(message = "Semestre obrigatório")
    Integer semester,

    @NotNull(message = "Status obrigatório")
    Boolean optative,

    @NotNull(message = "Créditos obrigatório")
    Integer credits
) {}
