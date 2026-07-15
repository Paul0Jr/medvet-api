package com.medvet.modules.subject.application;

import org.springframework.stereotype.Service;

import com.medvet.modules.subject.domain.entity.Subject;
import com.medvet.modules.subject.infrastructure.repository.SubjectRepository;
import com.medvet.shared.exception.EntityNotFoundException;
import com.medvet.shared.exception.InvalidOperationException;

import jakarta.transaction.Transactional;
import com.medvet.shared.service.ICacheVersionService;

@Service
@Transactional
public class PrerequisiteService implements IPrerequisiteService {
    private final SubjectRepository subjectRepository;
    private final ICacheVersionService cacheVersionService;

    public PrerequisiteService(SubjectRepository subjectRepository, ICacheVersionService cacheVersionService) {
        this.subjectRepository = subjectRepository;
        this.cacheVersionService = cacheVersionService;
    }

    @Override
    @org.springframework.cache.annotation.CacheEvict(value = "subjects", allEntries = true)
    public void addPrerequisite(Long subjectId, Long prerequisiteId) {
        if (subjectId.equals(prerequisiteId)) {
            throw new InvalidOperationException("Uma disciplina não pode ser pré-requisito de si mesma");
        }

        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new EntityNotFoundException("Disciplina com ID " + subjectId + " não encontrada"));

        Subject prerequisite = subjectRepository.findById(prerequisiteId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Pré-requisito com ID " + prerequisiteId + " não encontrado"));

        isValidPrerequisitePath(subjectId, prerequisiteId);

        subject.addPrerequisite(prerequisite);
        subject.setUpdated_at(java.time.LocalDateTime.now());
        subjectRepository.save(subject);
        cacheVersionService.updateVersion("subject");
    }

    @Override
    @org.springframework.cache.annotation.CacheEvict(value = "subjects", allEntries = true)
    public void removePrerequisite(Long subjectId, Long prerequisiteId) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new EntityNotFoundException("Disciplina com ID " + subjectId + " não encontrada"));

        Subject prerequisite = subjectRepository.findById(prerequisiteId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Pré-requisito com ID " + prerequisiteId + " não encontrado"));

        subject.removePrerequisite(prerequisite);
        subject.setUpdated_at(java.time.LocalDateTime.now());
        subjectRepository.save(subject);
        cacheVersionService.updateVersion("subject");
    }

    @Override
    public void isValidPrerequisitePath(Long subjectId, Long prerequisiteId) {
        if (subjectId.equals(prerequisiteId)) {
            throw new InvalidOperationException("Uma disciplina não pode ser pré-requisito de si mesma");
        }

        // Para evitar ciclos, precisamos verificar se o novo pré-requisito (prerequisiteId)
        // já depende direta ou indiretamente do assunto (subjectId).
        // Ou seja, se percorrermos os pré-requisitos a partir de prerequisiteId, não podemos alcançar subjectId.
        boolean hasCycle = hasPath(prerequisiteId, subjectId, new java.util.HashSet<>());
        if (hasCycle) {
            throw new InvalidOperationException("Esta relação cria um ciclo de pré-requisitos (dependência circular)");
        }
    }

    private boolean hasPath(Long currentId, Long targetId, java.util.Set<Long> visited) {
        if (currentId.equals(targetId)) {
            return true;
        }
        if (visited.contains(currentId)) {
            return false;
        }
        visited.add(currentId);

        Subject subject = subjectRepository.findById(currentId).orElse(null);
        if (subject == null) {
            return false;
        }

        for (Subject prereq : subject.getPrerequisites()) {
            if (hasPath(prereq.getId(), targetId, visited)) {
                return true;
            }
        }
        return false;
    }
}
