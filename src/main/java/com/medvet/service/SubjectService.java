package com.medvet.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.medvet.dto.SubjectMinimalDTO;
import com.medvet.dto.SubjectRequestDTO;
import com.medvet.dto.SubjectResponseDTO;
import com.medvet.entity.Subject;
import com.medvet.repository.SubjectRepository;

@Service
@Transactional
public class SubjectService {

    private final SubjectRepository subjectRepository;

    public SubjectService(SubjectRepository subjectRepository) {
        this.subjectRepository = subjectRepository;
    }

    public SubjectResponseDTO create(SubjectRequestDTO dto) {
        if (subjectRepository.findByCode(dto.code()).isPresent()) {
            throw new IllegalArgumentException("Código de disciplina já existe: " + dto.code());
        }

        Subject subject = new Subject(
                dto.code(),
                dto.name(),
                dto.workload(),
                dto.description(),
                dto.semester(),
                dto.optative(),
                dto.credits(),
                LocalDate.now(),
                LocalDate.now());

        Subject saved = subjectRepository.save(subject);
        return toResponseDTO(saved);
    }

    public SubjectResponseDTO findById(Long id) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Disciplina não encontrada: " + id));
        return toResponseDTO(subject);
    }

    public SubjectResponseDTO findByCode(Integer code) {
        Subject subject = subjectRepository.findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("Disciplina não encontrada: " + code));
        return toResponseDTO(subject);
    }

    public List<SubjectResponseDTO> findBySemester(Integer semester) {
        return subjectRepository.findBySemester(semester)
                .stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
    }

    public List<SubjectResponseDTO> findByName(String name) {
        return subjectRepository.findByName(name)
                .stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
    }

    public List<SubjectResponseDTO> findByProfessorId(Long professorId) {
        return subjectRepository.findByProfessorId(professorId)
                .stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
    }

    public List<SubjectResponseDTO> findAllRequired() {
        return subjectRepository.findAllRequiredSubjects()
                .stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
    }

    public SubjectResponseDTO update(Long id, SubjectRequestDTO dto) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Disciplina não encontrada: " + id));

        if (!subject.getCode().equals(dto.code()) && subjectRepository.findByCode(dto.code()).isPresent()) {
            throw new IllegalArgumentException("Código de disciplina já existe: " + dto.code());
        }

        subject.setCode(dto.code());
        subject.setName(dto.name());
        subject.setWorkload(dto.workload());
        subject.setDescription(dto.description());
        subject.setSemester(dto.semester());
        subject.setOptative(dto.optative());
        subject.setCredits(dto.credits());
        subject.setUpdated_at(LocalDate.now());

        Subject updated = subjectRepository.save(subject);
        return toResponseDTO(updated);
    }

    public void delete(Long id) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Disciplina não encontrada: " + id));

        if (subjectRepository.isUsedAsPrerequisite(subject)) {
            throw new IllegalArgumentException(
                    "Não é possível remover essa disciplina pois é pré-requisito de outra");
        }

        subjectRepository.delete(subject);
    }

    public void addPrerequisite(Long subjectId, Long prerequisiteId) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new IllegalArgumentException("Disciplina não encontrada: " + subjectId));

        Subject prerequisite = subjectRepository.findById(prerequisiteId)
                .orElseThrow(() -> new IllegalArgumentException("Pré-requisito não encontrado: " + prerequisiteId));

        if (subjectId.equals(prerequisiteId)) {
            throw new IllegalArgumentException("Uma disciplina não pode ser pré-requisito de si mesma");
        }

        subject.addPrerequisite(prerequisite);
        subjectRepository.save(subject);
    }

    public void removePrerequisite(Long subjectId, Long prerequisiteId) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new IllegalArgumentException("Disciplina não encontrada: " + subjectId));

        Subject prerequisite = subjectRepository.findById(prerequisiteId)
                .orElseThrow(() -> new IllegalArgumentException("Pré-requisito não encontrado: " + prerequisiteId));

        subject.removePrerequisite(prerequisite);
        subjectRepository.save(subject);
    }

    private SubjectResponseDTO toResponseDTO(Subject subject) {
        Set<SubjectMinimalDTO> prerequisites = subject.getPrerequisites()
                .stream()
                .map(s -> new SubjectMinimalDTO(s.getId(), s.getCode(), s.getName(), s.getSemester()))
                .collect(Collectors.toSet());

        var professors = subject.getProfessors()
                .stream()
                .map(p -> new com.medvet.dto.ProfessorMinimalDTO(p.getId(), p.getName()))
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
}
