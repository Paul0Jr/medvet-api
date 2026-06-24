package com.medvet.modules.student.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StudentRequestDTO(
    @NotBlank(message = "Nome obrigatório")
    String name,

    @NotBlank(message = "Email obrigatório")
    @com.medvet.shared.validation.RealEmail
    String email,

    @NotBlank(message = "Senha obrigatória")
    @Size(min = 8, message = "Senha deve ter no mínimo 8 caracteres")
    String password
) {}
