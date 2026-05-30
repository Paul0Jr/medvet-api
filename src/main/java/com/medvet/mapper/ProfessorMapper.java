package com.medvet.mapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.medvet.domain.dto.request.ProfessorRequestDTO;
import com.medvet.domain.dto.response.ProfessorResponseDTO;
import com.medvet.domain.dto.response.SubjectMinimalDTO;
import com.medvet.domain.entity.Professor;

@Component
public class ProfessorMapper {

    public ProfessorResponseDTO toResponseDTO(Professor professor) {
        Set<SubjectMinimalDTO> subjects = professor.getSubjects()
            .stream()
            .map(s -> new SubjectMinimalDTO(s.getId(), s.getCode(), s.getName(), s.getSemester()))
            .collect(Collectors.toSet());

        return new ProfessorResponseDTO(
            professor.getId(),
            professor.getCode(),
            professor.getName(),
            professor.getCreated_at(),
            subjects
        );
    }

    public Professor toProfessor(ProfessorRequestDTO dto) {
        return new Professor(
            dto.code(),
            dto.name(),
            LocalDate.now(),
            LocalDateTime.now()
        );
    }
}
