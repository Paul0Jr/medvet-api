package com.medvet.modules.professor.infrastructure.mapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.medvet.modules.professor.domain.entity.Professor;
import com.medvet.modules.professor.dto.request.ProfessorRequestDTO;
import com.medvet.modules.professor.dto.response.ProfessorResponseDTO;
import com.medvet.modules.subject.dto.response.SubjectMinimalDTO;

@Component
public class ProfessorMapper implements IProfessorMapper {

    @Override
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
                subjects);
    }

    @Override
    public Professor toEntity(ProfessorRequestDTO dto) {
        return new Professor(
                dto.code(),
                dto.name(),
                LocalDate.now(),
                LocalDateTime.now());
    }

    @Override
    public void updateEntity(ProfessorRequestDTO dto, Professor professor) {
        if (dto.name() != null)
            professor.setName(dto.name());
        if (dto.code() != null)
            professor.setCode(dto.code());

        professor.setUpdated_at(LocalDateTime.now());
    }

}
