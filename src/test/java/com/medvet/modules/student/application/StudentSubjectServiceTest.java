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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class StudentSubjectServiceTest {

    private StudentSubjectRepository studentSubjectRepository;
    private StudentRepository studentRepository;
    private SubjectRepository subjectRepository;
    private StudentSubjectService studentSubjectService;

    private Student student;
    private Subject prerequisite;
    private Subject mainSubject;

    @BeforeEach
    void setUp() {
        studentSubjectRepository = mock(StudentSubjectRepository.class);
        studentRepository = mock(StudentRepository.class);
        subjectRepository = mock(SubjectRepository.class);
        studentSubjectService = new StudentSubjectService(studentSubjectRepository, studentRepository, subjectRepository);

        student = new Student("João", "joao@email.com", "senha123", LocalDate.now(), LocalDateTime.now());
        student.setId(1L);

        prerequisite = new Subject(101, "Prereq", 60, 1, false, 4, LocalDate.now(), LocalDateTime.now());
        prerequisite.setId(10L);

        mainSubject = new Subject(102, "Main", 60, 2, false, 4, LocalDate.now(), LocalDateTime.now());
        mainSubject.setId(20L);
        mainSubject.setPrerequisites(Set.of(prerequisite));
    }

    @Test
    void associateSubject_ShouldThrowEntityNotFoundException_WhenStudentDoesNotExist() {
        when(studentRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> 
            studentSubjectService.associateSubject(1L, 20L, EnrollmentStatus.CURSANDO)
        );
    }

    @Test
    void associateSubject_ShouldThrowEntityNotFoundException_WhenSubjectDoesNotExist() {
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(subjectRepository.findById(20L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> 
            studentSubjectService.associateSubject(1L, 20L, EnrollmentStatus.CURSANDO)
        );
    }

    @Test
    void associateSubject_ShouldSucceedAsCursando_WhenPrerequisiteIsCompleted() {
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(subjectRepository.findById(20L)).thenReturn(Optional.of(mainSubject));
        when(studentSubjectRepository.findByStudentIdAndSubjectId(1L, 20L)).thenReturn(Optional.empty());
        
        // Mock that prerequisite progress is CONCLUIDA
        StudentSubject prereqProgress = new StudentSubject(student, prerequisite, EnrollmentStatus.CONCLUIDA);
        when(studentSubjectRepository.findByStudentIdAndSubjectId(1L, 10L)).thenReturn(Optional.of(prereqProgress));
        when(studentSubjectRepository.save(any(StudentSubject.class))).thenAnswer(invocation -> invocation.getArgument(0));

        StudentSubject result = studentSubjectService.associateSubject(1L, 20L, EnrollmentStatus.CURSANDO);

        assertNotNull(result);
        assertEquals(EnrollmentStatus.CURSANDO, result.getStatus());
        assertEquals(student, result.getStudent());
        assertEquals(mainSubject, result.getSubject());
        verify(studentSubjectRepository, times(1)).save(any(StudentSubject.class));
    }

    @Test
    void associateSubject_ShouldThrowInvalidOperationException_WhenPrerequisiteNotCompleted_ForCursando() {
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(subjectRepository.findById(20L)).thenReturn(Optional.of(mainSubject));
        when(studentSubjectRepository.findByStudentIdAndSubjectId(1L, 20L)).thenReturn(Optional.empty());
        
        // Mock that the prerequisite progress does not exist for the student
        when(studentSubjectRepository.findByStudentIdAndSubjectId(1L, 10L)).thenReturn(Optional.empty());

        assertThrows(InvalidOperationException.class, () -> 
            studentSubjectService.associateSubject(1L, 20L, EnrollmentStatus.CURSANDO)
        );
    }

    @Test
    void associateSubject_ShouldThrowInvalidOperationException_WhenPrerequisiteNotCompleted_ForConcluidas() {
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(subjectRepository.findById(20L)).thenReturn(Optional.of(mainSubject));
        when(studentSubjectRepository.findByStudentIdAndSubjectId(1L, 20L)).thenReturn(Optional.empty());
        
        // Mock that the prerequisite progress does not exist for the student
        when(studentSubjectRepository.findByStudentIdAndSubjectId(1L, 10L)).thenReturn(Optional.empty());

        assertThrows(InvalidOperationException.class, () -> 
            studentSubjectService.associateSubject(1L, 20L, EnrollmentStatus.CONCLUIDA)
        );
    }

    @Test
    void associateSubject_ShouldThrowInvalidOperationException_WhenPrerequisiteIsOnlyCursando_ForConcluidas() {
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(subjectRepository.findById(20L)).thenReturn(Optional.of(mainSubject));
        when(studentSubjectRepository.findByStudentIdAndSubjectId(1L, 20L)).thenReturn(Optional.empty());
        
        // Mock that prerequisite progress exists but is CURSANDO
        StudentSubject prereqProgress = new StudentSubject(student, prerequisite, EnrollmentStatus.CURSANDO);
        when(studentSubjectRepository.findByStudentIdAndSubjectId(1L, 10L)).thenReturn(Optional.of(prereqProgress));

        assertThrows(InvalidOperationException.class, () -> 
            studentSubjectService.associateSubject(1L, 20L, EnrollmentStatus.CONCLUIDA)
        );
    }

    @Test
    void associateSubject_ShouldThrowInvalidOperationException_WhenPrerequisiteIsOnlyCursando_ForCursando() {
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(subjectRepository.findById(20L)).thenReturn(Optional.of(mainSubject));
        when(studentSubjectRepository.findByStudentIdAndSubjectId(1L, 20L)).thenReturn(Optional.empty());
        
        // Mock that prerequisite progress exists but is CURSANDO
        StudentSubject prereqProgress = new StudentSubject(student, prerequisite, EnrollmentStatus.CURSANDO);
        when(studentSubjectRepository.findByStudentIdAndSubjectId(1L, 10L)).thenReturn(Optional.of(prereqProgress));

        assertThrows(InvalidOperationException.class, () -> 
            studentSubjectService.associateSubject(1L, 20L, EnrollmentStatus.CURSANDO)
        );
    }

    @Test
    void associateSubject_ShouldSucceed_WhenPrerequisiteIsCompleted_ForConcluidas() {
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(subjectRepository.findById(20L)).thenReturn(Optional.of(mainSubject));
        when(studentSubjectRepository.findByStudentIdAndSubjectId(1L, 20L)).thenReturn(Optional.empty());
        
        // Mock that prerequisite progress is CONCLUIDA
        StudentSubject prereqProgress = new StudentSubject(student, prerequisite, EnrollmentStatus.CONCLUIDA);
        when(studentSubjectRepository.findByStudentIdAndSubjectId(1L, 10L)).thenReturn(Optional.of(prereqProgress));
        when(studentSubjectRepository.save(any(StudentSubject.class))).thenAnswer(invocation -> invocation.getArgument(0));

        StudentSubject result = studentSubjectService.associateSubject(1L, 20L, EnrollmentStatus.CONCLUIDA);

        assertNotNull(result);
        assertEquals(EnrollmentStatus.CONCLUIDA, result.getStatus());
        verify(studentSubjectRepository, times(1)).save(any(StudentSubject.class));
    }

    @Test
    void updateStatus_ShouldSucceed_WhenChangingToConcluidaWithPrerequisitesCompleted() {
        StudentSubject existingProgress = new StudentSubject(student, mainSubject, EnrollmentStatus.CURSANDO);
        when(studentSubjectRepository.findByStudentIdAndSubjectId(1L, 20L)).thenReturn(Optional.of(existingProgress));
        
        // Mock that prerequisite progress is CONCLUIDA
        StudentSubject prereqProgress = new StudentSubject(student, prerequisite, EnrollmentStatus.CONCLUIDA);
        when(studentSubjectRepository.findByStudentIdAndSubjectId(1L, 10L)).thenReturn(Optional.of(prereqProgress));
        when(studentSubjectRepository.save(any(StudentSubject.class))).thenAnswer(invocation -> invocation.getArgument(0));

        StudentSubject result = studentSubjectService.updateStatus(1L, 20L, EnrollmentStatus.CONCLUIDA);

        assertNotNull(result);
        assertEquals(EnrollmentStatus.CONCLUIDA, result.getStatus());
        verify(studentSubjectRepository, times(1)).save(existingProgress);
    }

    @Test
    void disassociateSubject_ShouldDeleteAssociation_WhenItExists() {
        StudentSubject existingProgress = new StudentSubject(student, mainSubject, EnrollmentStatus.CURSANDO);
        when(studentSubjectRepository.findByStudentIdAndSubjectId(1L, 20L)).thenReturn(Optional.of(existingProgress));

        studentSubjectService.disassociateSubject(1L, 20L);

        verify(studentSubjectRepository, times(1)).delete(existingProgress);
    }

    @Test
    void disassociateSubject_ShouldThrowEntityNotFoundException_WhenItDoesNotExist() {
        when(studentSubjectRepository.findByStudentIdAndSubjectId(1L, 20L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> 
            studentSubjectService.disassociateSubject(1L, 20L)
        );
    }
}
