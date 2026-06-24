package com.medvet.modules.student.application;

import com.medvet.modules.student.domain.entity.EnrollmentStatus;
import com.medvet.modules.student.domain.entity.StudentSubject;

import java.util.List;

public interface IStudentSubjectService {

    StudentSubject associateSubject(Long studentId, Long subjectId, EnrollmentStatus status);

    StudentSubject updateStatus(Long studentId, Long subjectId, EnrollmentStatus status);

    void disassociateSubject(Long studentId, Long subjectId);

    List<StudentSubject> getProgress(Long studentId);
}
