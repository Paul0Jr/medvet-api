package com.medvet.modules.professor.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record ProfessorRequestDTO(
    @NotNull(message = "Código obrigatório")
    Integer code,

    @NotBlank(message = "Nome obrigatório")
    String name,

    @NotBlank(message = "Status obrigatório")
    String status,

    @NotBlank(message = "Cargo obrigatório")
    @Pattern(
        regexp = "^(Adjunto|Temporario|Associado|Auxiliar|Assistente)$",
        message = "Cargo inválido. Deve ser um dos seguintes: Adjunto, Temporario, Associado, Auxiliar ou Assistente"
    )
    String position,

    @NotBlank(message = "E-mail obrigatório")
    @jakarta.validation.constraints.Email(message = "E-mail inválido")
    String email
) {}
