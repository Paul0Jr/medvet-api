package com.medvet.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.medvet.domain.dto.request.SubjectRequestDTO;
import com.medvet.domain.dto.response.SubjectResponseDTO;
import com.medvet.domain.entity.Subject;
import com.medvet.domain.exception.DuplicateEntityException;
import com.medvet.domain.exception.EntityNotFoundException;
import com.medvet.domain.exception.InvalidOperationException;
import com.medvet.domain.interfaces.ISubjectService;
import com.medvet.mapper.SubjectMapper;
import com.medvet.repository.SubjectRepository;

@Service
@Transactional
public class SubjectService implements ISubjectService {

    private final SubjectRepository subjectRepository;
    private final SubjectMapper subjectMapper;

    public SubjectService(SubjectRepository subjectRepository, SubjectMapper subjectMapper) {
        this.subjectRepository = subjectRepository;
        this.subjectMapper = subjectMapper;
    }

    @Override
    public SubjectResponseDTO create(SubjectRequestDTO dto) {
        if (subjectRepository.findByCode(dto.code()).isPresent()) {
            throw new DuplicateEntityException("Disciplina com código " + dto.code() + " já existe");
        }

        Subject subject = subjectMapper.toSubject(dto);
        Subject saved = subjectRepository.save(subject);
        return subjectMapper.toResponseDTO(saved);
    }

    @Override
    public SubjectResponseDTO findById(Long id) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Disciplina com ID " + id + " não encontrada"));
        return subjectMapper.toResponseDTO(subject);
    }

    @Override
    public SubjectResponseDTO findByCode(Integer code) {
        Subject subject = subjectRepository.findByCode(code)
                .orElseThrow(() -> new EntityNotFoundException("Disciplina com código " + code + " não encontrada"));
        return subjectMapper.toResponseDTO(subject);
    }

    @Override
    public List<SubjectResponseDTO> findBySemester(Integer semester) {
        return subjectRepository.findBySemester(semester)
                .stream()
                .map(subjectMapper::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<SubjectResponseDTO> findByName(String name) {
        return subjectRepository.findByName(name)
                .stream()
                .map(subjectMapper::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<SubjectResponseDTO> findByProfessorId(Long professorId) {
        return subjectRepository.findByProfessorId(professorId)
                .stream()
                .map(subjectMapper::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<SubjectResponseDTO> findAllRequired() {
        return subjectRepository.findAllRequiredSubjects()
                .stream()
                .map(subjectMapper::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    public SubjectResponseDTO update(Long id, SubjectRequestDTO dto) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Disciplina com ID " + id + " não encontrada"));

        if (!subject.getCode().equals(dto.code()) && subjectRepository.findByCode(dto.code()).isPresent()) {
            throw new DuplicateEntityException("Disciplina com código " + dto.code() + " já existe");
        }

        subject.setCode(dto.code());
        subject.setName(dto.name());
        subject.setWorkload(dto.workload());
        subject.setDescription(dto.description());
        subject.setSemester(dto.semester());
        subject.setOptative(dto.optative());
        subject.setCredits(dto.credits());

        Subject updated = subjectRepository.save(subject);
        return subjectMapper.toResponseDTO(updated);
    }

    @Override
    public void delete(Long id) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Disciplina com ID " + id + " não encontrada"));

        if (subjectRepository.isUsedAsPrerequisite(subject)) {
            throw new InvalidOperationException(
                    "Não é possível remover essa disciplina pois é pré-requisito de outra");
        }

        subjectRepository.delete(subject);
    }

    @Override
    public void addPrerequisite(Long subjectId, Long prerequisiteId) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new EntityNotFoundException("Disciplina com ID " + subjectId + " não encontrada"));

        Subject prerequisite = subjectRepository.findById(prerequisiteId)
                .orElseThrow(() -> new EntityNotFoundException("Pré-requisito com ID " + prerequisiteId + " não encontrado"));

        if (subjectId.equals(prerequisiteId)) {
            throw new InvalidOperationException("Uma disciplina não pode ser pré-requisito de si mesma");
        }

        subject.addPrerequisite(prerequisite);
        subjectRepository.save(subject);
    }

    @Override
    public void removePrerequisite(Long subjectId, Long prerequisiteId) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new EntityNotFoundException("Disciplina com ID " + subjectId + " não encontrada"));

        Subject prerequisite = subjectRepository.findById(prerequisiteId)
                .orElseThrow(() -> new EntityNotFoundException("Pré-requisito com ID " + prerequisiteId + " não encontrado"));

        subject.removePrerequisite(prerequisite);
        subjectRepository.save(subject);
    }
}
