package com.medvet.modules.subject.infrastructure.mapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.medvet.modules.professor.dto.response.ProfessorMinimalDTO;
import com.medvet.modules.subject.domain.entity.Subject;
import com.medvet.modules.subject.dto.request.SubjectRequestDTO;
import com.medvet.modules.subject.dto.response.SubjectMinimalDTO;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;

@Component
public class SubjectMapper implements ISubjectMapper {

    @Override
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
                prerequisites);
    }

    @Override
    public Subject toEntity(SubjectRequestDTO dto) {
        return new Subject(
                dto.code(),
                dto.name(),
                dto.workload(),
                dto.description(),
                dto.semester(),
                dto.optative(),
                dto.credits(),
                LocalDate.now(),
                LocalDateTime.now());
    }

    @Override
    public void updateEntity(SubjectRequestDTO dto, Subject subject) {
        if (dto.code() != null)
            subject.setCode(dto.code());
        if (dto.name() != null)
            subject.setName(dto.name());
        if (dto.workload() != null)
            subject.setWorkload(dto.workload());
        if (dto.description() != null)
            subject.setDescription(dto.description());
        if (dto.semester() != null)
            subject.setSemester(dto.semester());
        if (dto.credits() != null)
            subject.setCode(dto.code());
        subject.setUpdated_at(LocalDateTime.now());
    }
}
