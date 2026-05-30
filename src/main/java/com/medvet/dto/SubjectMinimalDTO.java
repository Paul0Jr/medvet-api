package com.medvet.dto;

public record SubjectMinimalDTO(
    Long id,
    Integer code,
    String name,
    Integer semester
) {}
