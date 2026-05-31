package com.medvet.domain.interfaces;

public interface ISubjectAssignmentService {
    void assignSubject(Long professorId, Long subjectId);
    void unassignSubject(Long professorId, Long subjectId);
}
