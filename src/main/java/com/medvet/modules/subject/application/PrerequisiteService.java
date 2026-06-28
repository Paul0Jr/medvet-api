package com.medvet.modules.subject.application;

import org.springframework.stereotype.Service;

import com.medvet.modules.subject.domain.entity.Subject;
import com.medvet.modules.subject.infrastructure.repository.SubjectRepository;
import com.medvet.shared.exception.EntityNotFoundException;
import com.medvet.shared.exception.InvalidOperationException;

import jakarta.transaction.Transactional;

@Service
@Transactional
public class PrerequisiteService implements IPrerequisiteService {
    private final SubjectRepository subjectRepository;

    public PrerequisiteService(SubjectRepository subjectRepository) {
        this.subjectRepository = subjectRepository;
    }

    @Override
    public void addPrerequisite(Long subjectId, Long prerequisiteId) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new EntityNotFoundException("Disciplina com ID " + subjectId + " não encontrada"));

        Subject prerequisite = subjectRepository.findById(prerequisiteId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Pré-requisito com ID " + prerequisiteId + " não encontrado"));

        if (subjectId.equals(prerequisiteId)) {
            throw new InvalidOperationException("Uma disciplina não pode ser pré-requisito de si mesma");
        }

        subject.addPrerequisite(prerequisite);
        subject.setUpdated_at(java.time.LocalDateTime.now());
        subjectRepository.save(subject);
    }

    @Override
    public void removePrerequisite(Long subjectId, Long prerequisiteId) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new EntityNotFoundException("Disciplina com ID " + subjectId + " não encontrada"));

        Subject prerequisite = subjectRepository.findById(prerequisiteId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Pré-requisito com ID " + prerequisiteId + " não encontrado"));

        subject.removePrerequisite(prerequisite);
        subject.setUpdated_at(java.time.LocalDateTime.now());
        subjectRepository.save(subject);
    }

    @Override
    public void isValidPrerequisitePath(Long s1, Long s2) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'isValidPrerequisitePath'");
    }
}
