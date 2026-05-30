package com.medvet.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.medvet.dto.ProfessorRequestDTO;
import com.medvet.dto.ProfessorResponseDTO;
import com.medvet.dto.SubjectMinimalDTO;
import com.medvet.entity.Professor;
import com.medvet.entity.Subject;
import com.medvet.repository.ProfessorRepository;
import com.medvet.repository.SubjectRepository;

@Service
@Transactional
public class ProfessorService {

    private final ProfessorRepository professorRepository;
    private final SubjectRepository subjectRepository;

    public ProfessorService(ProfessorRepository professorRepository, SubjectRepository subjectRepository) {
        this.professorRepository = professorRepository;
        this.subjectRepository = subjectRepository;
    }

    public ProfessorResponseDTO create(ProfessorRequestDTO dto) {
        Professor professor = new Professor(
            dto.code(),
            dto.name(),
            LocalDate.now(),
            LocalDateTime.now()
        );

        Professor saved = professorRepository.save(professor);
        return toResponseDTO(saved);
    }

    public ProfessorResponseDTO findById(Long id) {
        Professor professor = professorRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Professor não encontrado: " + id));
        return toResponseDTO(professor);
    }

    public List<ProfessorResponseDTO> findByName(String name) {
        return professorRepository.findByName(name)
            .stream()
            .map(this::toResponseDTO)
            .collect(Collectors.toList());
    }

    public List<ProfessorResponseDTO> findBySubjectId(Long subjectId) {
        return professorRepository.findBySubjectId(subjectId)
            .stream()
            .map(this::toResponseDTO)
            .collect(Collectors.toList());
    }

    public List<ProfessorResponseDTO> findAllWithSubjects() {
        return professorRepository.findAllWithSubjects()
            .stream()
            .map(this::toResponseDTO)
            .collect(Collectors.toList());
    }

    public ProfessorResponseDTO update(Long id, ProfessorRequestDTO dto) {
        Professor professor = professorRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Professor não encontrado: " + id));

        professor.setCode(dto.code());
        professor.setName(dto.name());
        professor.setUpdated_at(LocalDateTime.now());

        Professor updated = professorRepository.save(professor);
        return toResponseDTO(updated);
    }

    public void delete(Long id) {
        Professor professor = professorRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Professor não encontrado: " + id));

        professor.getSubjects().clear();
        professorRepository.delete(professor);
    }

    public void assignSubject(Long professorId, Long subjectId) {
        Professor professor = professorRepository.findById(professorId)
            .orElseThrow(() -> new IllegalArgumentException("Professor não encontrado: " + professorId));

        Subject subject = subjectRepository.findById(subjectId)
            .orElseThrow(() -> new IllegalArgumentException("Disciplina não encontrada: " + subjectId));

        professor.addSubject(subject);
        professorRepository.save(professor);
    }

    public void unassignSubject(Long professorId, Long subjectId) {
        Professor professor = professorRepository.findById(professorId)
            .orElseThrow(() -> new IllegalArgumentException("Professor não encontrado: " + professorId));

        Subject subject = subjectRepository.findById(subjectId)
            .orElseThrow(() -> new IllegalArgumentException("Disciplina não encontrada: " + subjectId));

        professor.removeSubject(subject);
        professorRepository.save(professor);
    }

    private ProfessorResponseDTO toResponseDTO(Professor professor) {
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
}
