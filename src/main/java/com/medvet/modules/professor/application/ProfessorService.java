package com.medvet.modules.professor.application;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.medvet.modules.professor.domain.entity.Professor;
import com.medvet.modules.professor.domain.interfaces.IProfessorService;
import com.medvet.modules.professor.dto.request.ProfessorRequestDTO;
import com.medvet.modules.professor.dto.response.ProfessorResponseDTO;
import com.medvet.modules.professor.infraestuture.mapper.ProfessorMapper;
import com.medvet.modules.professor.infraestuture.repository.ProfessorRepository;
import com.medvet.modules.subject.infraestuture.repository.SubjectRepository;
import com.medvet.shared.exception.EntityNotFoundException;

@Service
@Transactional
public class ProfessorService implements IProfessorService {

    private final ProfessorRepository professorRepository;
    private final ProfessorMapper professorMapper;

    public ProfessorService(
        ProfessorRepository professorRepository,
        SubjectRepository subjectRepository,
        ProfessorMapper professorMapper) {
        this.professorRepository = professorRepository;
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

}
