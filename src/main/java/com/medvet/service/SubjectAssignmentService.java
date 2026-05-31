package com.medvet.service;

import org.springframework.stereotype.Service;

import com.medvet.domain.entity.Professor;
import com.medvet.domain.entity.Subject;
import com.medvet.domain.interfaces.ISubjectAssignmentService;
import com.medvet.exception.EntityNotFoundException;
import com.medvet.mapper.ProfessorMapper;
import com.medvet.repository.ProfessorRepository;
import com.medvet.repository.SubjectRepository;

@Service
public class SubjectAssignmentService implements ISubjectAssignmentService {

    private final ProfessorRepository professorRepository;
    private final SubjectRepository subjectRepository;

    public SubjectAssignmentService(
            ProfessorRepository professorRepository,
            SubjectRepository subjectRepository,
            ProfessorMapper professorMapper) {
        this.subjectRepository = subjectRepository;
        this.professorRepository = professorRepository;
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
