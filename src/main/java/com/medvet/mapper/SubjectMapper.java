package com.medvet.mapper;

import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.medvet.domain.dto.request.SubjectRequestDTO;
import com.medvet.domain.dto.response.ProfessorMinimalDTO;
import com.medvet.domain.dto.response.SubjectMinimalDTO;
import com.medvet.domain.dto.response.SubjectResponseDTO;
import com.medvet.domain.entity.Subject;

@Component
public class SubjectMapper {

    public SubjectResponseDTO toResponseDTO(Subject subject) {
        Set<ProfessorMinimalDTO> professors = subject.getProfessors()
            .stream()
            .map(p -> new ProfessorMinimalDTO(p.getId(), p.getName()))
            .collect(Collectors.toSet());

        Set<SubjectMinimalDTO> prerequisites = subject.getPrerequisites()
            .stream()
            .map(s -> new SubjectMinimalDTO(s.getId(), s.getCode(), s.getName(), s.getSemester()))
            .collect(Collectors.toSet());

        return new SubjectResponseDTO(
            subject.getId(),
            subject.getCode(),
            subject.getName(),
            subject.getWorkload(),
            subject.getDescription(),
            subject.getSemester(),
            subject.getOptative(),
            subject.getCredits(),
            subject.getCreated_at(),
            professors,
            prerequisites
        );
    }

    public Subject toSubject(SubjectRequestDTO dto) {
        return new Subject(
            dto.code(),
            dto.name(),
            dto.workload(),
            dto.description(),
            dto.semester(),
            dto.optative(),
            dto.credits(),
            LocalDate.now(),
            LocalDate.now()
        );
    }
}
