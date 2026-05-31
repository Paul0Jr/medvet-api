package com.medvet.modules.subject.application;

public interface ISubjectAssignmentService {
    void assignSubject(Long professorId, Long subjectId);
    void unassignSubject(Long professorId, Long subjectId);
}
