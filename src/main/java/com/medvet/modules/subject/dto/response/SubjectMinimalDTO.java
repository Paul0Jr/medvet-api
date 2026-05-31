package com.medvet.modules.subject.dto.response;

public record SubjectMinimalDTO(
    Long id,
    Integer code,
    String name,
    Integer semester
) {}
