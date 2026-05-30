package com.medvet.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.medvet.domain.dto.request.ProfessorRequestDTO;
import com.medvet.domain.dto.response.ProfessorResponseDTO;
import com.medvet.domain.entity.Professor;
import com.medvet.domain.entity.Subject;
import com.medvet.domain.exception.EntityNotFoundException;
import com.medvet.domain.interfaces.IProfessorService;
import com.medvet.mapper.ProfessorMapper;
import com.medvet.repository.ProfessorRepository;
import com.medvet.repository.SubjectRepository;

@Service
@Transactional
public class ProfessorService implements IProfessorService {

    private final ProfessorRepository professorRepository;
    private final SubjectRepository subjectRepository;
    private final ProfessorMapper professorMapper;

    public ProfessorService(
        ProfessorRepository professorRepository,
        SubjectRepository subjectRepository,
        ProfessorMapper professorMapper) {
        this.professorRepository = professorRepository;
        this.subjectRepository = subjectRepository;
        this.professorMapper = professorMapper;
    }

    @Override
    public ProfessorResponseDTO create(ProfessorRequestDTO dto) {
        Professor professor = professorMapper.toProfessor(dto);
        Professor saved = professorRepository.save(professor);
        return professorMapper.toResponseDTO(saved);
    }

    @Override
    public ProfessorResponseDTO findById(Long id) {
        Professor professor = professorRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Professor com ID " + id + " não encontrado"));
        return professorMapper.toResponseDTO(professor);
    }

    @Override
    public ProfessorResponseDTO update(Long id, ProfessorRequestDTO dto) {
        Professor professor = professorRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Professor com ID " + id + " não encontrado"));

        professor.setCode(dto.code());
        professor.setName(dto.name());

        Professor updated = professorRepository.save(professor);
        return professorMapper.toResponseDTO(updated);
    }

    @Override
    public void delete(Long id) {
        Professor professor = professorRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Professor com ID " + id + " não encontrado"));

        professor.getSubjects().clear();
        professorRepository.delete(professor);
    }

    @Override
    public List<ProfessorResponseDTO> findByName(String name) {
        return professorRepository.findByName(name)
            .stream()
            .map(professorMapper::toResponseDTO)
            .collect(Collectors.toList());
    }

    @Override
    public List<ProfessorResponseDTO> findBySubjectId(Long subjectId) {
        return professorRepository.findBySubjectId(subjectId)
            .stream()
            .map(professorMapper::toResponseDTO)
            .collect(Collectors.toList());
    }

    @Override
    public List<ProfessorResponseDTO> findAllWithSubjects() {
        return professorRepository.findAllWithSubjects()
            .stream()
            .map(professorMapper::toResponseDTO)
            .collect(Collectors.toList());
    }

    @Override
    public void assignSubject(Long professorId, Long subjectId) {
        Professor professor = professorRepository.findById(professorId)
            .orElseThrow(() -> new EntityNotFoundException("Professor com ID " + professorId + " não encontrado"));

        Subject subject = subjectRepository.findById(subjectId)
            .orElseThrow(() -> new EntityNotFoundException("Disciplina com ID " + subjectId + " não encontrada"));

        professor.addSubject(subject);
        professorRepository.save(professor);
    }

    @Override
    public void unassignSubject(Long professorId, Long subjectId) {
        Professor professor = professorRepository.findById(professorId)
            .orElseThrow(() -> new EntityNotFoundException("Professor com ID " + professorId + " não encontrado"));

        Subject subject = subjectRepository.findById(subjectId)
            .orElseThrow(() -> new EntityNotFoundException("Disciplina com ID " + subjectId + " não encontrada"));

        professor.removeSubject(subject);
        professorRepository.save(professor);
    }
}
