package com.medvet.modules.subject.application;

import org.springframework.stereotype.Service;

import com.medvet.modules.professor.domain.entity.Professor;
import com.medvet.modules.professor.infrastructure.mapper.ProfessorMapper;
import com.medvet.modules.professor.infrastructure.repository.ProfessorRepository;
import com.medvet.modules.subject.domain.entity.Subject;
import com.medvet.modules.subject.infrastructure.repository.SubjectRepository;
import com.medvet.shared.exception.EntityNotFoundException;
import org.springframework.transaction.annotation.Transactional;
import com.medvet.shared.service.ICacheVersionService;

@Service
@Transactional
public class SubjectAssignmentService implements ISubjectAssignmentService {

    private final ProfessorRepository professorRepository;
    private final SubjectRepository subjectRepository;
    private final ICacheVersionService cacheVersionService;

    public SubjectAssignmentService(
            ProfessorRepository professorRepository,
            SubjectRepository subjectRepository,
            ProfessorMapper professorMapper,
            ICacheVersionService cacheVersionService) {
        this.subjectRepository = subjectRepository;
        this.professorRepository = professorRepository;
        this.cacheVersionService = cacheVersionService;
    }

    @Override
    @org.springframework.cache.annotation.Caching(evict = {
        @org.springframework.cache.annotation.CacheEvict(value = "professors", allEntries = true),
        @org.springframework.cache.annotation.CacheEvict(value = "subjects", allEntries = true)
    })
    public void assignSubject(Long professorId, Long subjectId) {
        Professor professor = professorRepository.findById(professorId)
                .orElseThrow(() -> new EntityNotFoundException("Professor com ID " + professorId + " não encontrado"));

        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new EntityNotFoundException("Disciplina com ID " + subjectId + " não encontrada"));

        professor.addSubject(subject);
        professor.setUpdated_at(java.time.LocalDateTime.now());
        subject.setUpdated_at(java.time.LocalDateTime.now());
        professorRepository.save(professor);
        subjectRepository.save(subject);
        cacheVersionService.updateVersion("subject");
        cacheVersionService.updateVersion("professor");
    }

    @Override
    @org.springframework.cache.annotation.Caching(evict = {
        @org.springframework.cache.annotation.CacheEvict(value = "professors", allEntries = true),
        @org.springframework.cache.annotation.CacheEvict(value = "subjects", allEntries = true)
    })
    public void unassignSubject(Long professorId, Long subjectId) {
        Professor professor = professorRepository.findById(professorId)
                .orElseThrow(() -> new EntityNotFoundException("Professor com ID " + professorId + " não encontrado"));

        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new EntityNotFoundException("Disciplina com ID " + subjectId + " não encontrada"));

        professor.removeSubject(subject);
        professor.setUpdated_at(java.time.LocalDateTime.now());
        subject.setUpdated_at(java.time.LocalDateTime.now());
        professorRepository.save(professor);
        subjectRepository.save(subject);
        cacheVersionService.updateVersion("subject");
        cacheVersionService.updateVersion("professor");
    }
}
