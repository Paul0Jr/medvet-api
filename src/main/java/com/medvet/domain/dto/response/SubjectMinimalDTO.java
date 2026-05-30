package com.medvet.domain.dto.response;

public record SubjectMinimalDTO(
    Long id,
    Integer code,
    String name,
    Integer semester
) {}
