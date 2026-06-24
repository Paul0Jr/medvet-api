package com.medvet.modules.student.application;

import com.medvet.modules.student.domain.entity.EnrollmentStatus;
import com.medvet.modules.student.domain.entity.Student;
import com.medvet.modules.student.domain.entity.StudentSubject;
import com.medvet.modules.student.infrastructure.repository.StudentRepository;
import com.medvet.modules.student.infrastructure.repository.StudentSubjectRepository;
import com.medvet.modules.subject.domain.entity.Subject;
import com.medvet.modules.subject.infrastructure.repository.SubjectRepository;
import com.medvet.shared.exception.EntityNotFoundException;
import com.medvet.shared.exception.InvalidOperationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class StudentSubjectService implements IStudentSubjectService {

    private final StudentSubjectRepository studentSubjectRepository;
    private final StudentRepository studentRepository;
    private final SubjectRepository subjectRepository;

    public StudentSubjectService(
            StudentSubjectRepository studentSubjectRepository,
            StudentRepository studentRepository,
            SubjectRepository subjectRepository) {
        this.studentSubjectRepository = studentSubjectRepository;
        this.studentRepository = studentRepository;
        this.subjectRepository = subjectRepository;
    }

    @Override
    public StudentSubject associateSubject(Long studentId, Long subjectId, EnrollmentStatus status) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new EntityNotFoundException("Estudante com ID " + studentId + " não encontrado."));

        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new EntityNotFoundException("Disciplina com ID " + subjectId + " não encontrada."));

        Optional<StudentSubject> existing = studentSubjectRepository.findByStudentIdAndSubjectId(studentId, subjectId);
        if (existing.isPresent()) {
            return updateStatus(studentId, subjectId, status);
        }

        if (status == EnrollmentStatus.CONCLUIDA || status == EnrollmentStatus.CURSANDO) {
            validatePrerequisites(studentId, subject, status);
        }

        StudentSubject studentSubject = new StudentSubject(student, subject, status);
        return studentSubjectRepository.save(studentSubject);
    }

    @Override
    public StudentSubject updateStatus(Long studentId, Long subjectId, EnrollmentStatus status) {
        StudentSubject studentSubject = studentSubjectRepository.findByStudentIdAndSubjectId(studentId, subjectId)
                .orElseThrow(() -> new EntityNotFoundException("Associação da disciplina com ID " + subjectId + " não encontrada para o estudante."));

        if (studentSubject.getStatus() == status) {
            return studentSubject;
        }

        if (status == EnrollmentStatus.CONCLUIDA || status == EnrollmentStatus.CURSANDO) {
            validatePrerequisites(studentId, studentSubject.getSubject(), status);
        }

        studentSubject.setStatus(status);
        return studentSubjectRepository.save(studentSubject);
    }

    @Override
    public void disassociateSubject(Long studentId, Long subjectId) {
        StudentSubject studentSubject = studentSubjectRepository.findByStudentIdAndSubjectId(studentId, subjectId)
                .orElseThrow(() -> new EntityNotFoundException("Associação da disciplina com ID " + subjectId + " não encontrada para o estudante."));
        studentSubjectRepository.delete(studentSubject);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentSubject> getProgress(Long studentId) {
        if (!studentRepository.existsById(studentId)) {
            throw new EntityNotFoundException("Estudante com ID " + studentId + " não encontrado.");
        }
        return studentSubjectRepository.findByStudentId(studentId);
    }

    private void validatePrerequisites(Long studentId, Subject subject, EnrollmentStatus status) {
        String action = status == EnrollmentStatus.CONCLUIDA ? "concluir" : "cursar";
        for (Subject prereq : subject.getPrerequisites()) {
            Optional<StudentSubject> progress = studentSubjectRepository.findByStudentIdAndSubjectId(studentId, prereq.getId());
            if (progress.isEmpty() || progress.get().getStatus() != EnrollmentStatus.CONCLUIDA) {
                throw new InvalidOperationException("Não é possível " + action + " a disciplina '" + subject.getName()
                        + "' porque o pré-requisito '" + prereq.getName() + "' não foi concluído.");
            }
        }
    }
}
