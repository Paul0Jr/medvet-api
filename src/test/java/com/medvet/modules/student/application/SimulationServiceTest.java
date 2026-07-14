package com.medvet.modules.student.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import com.medvet.modules.student.domain.entity.Student;
import com.medvet.modules.student.domain.entity.StudentSubject;
import com.medvet.modules.student.domain.entity.EnrollmentStatus;
import com.medvet.modules.student.dto.response.SimulationResponseDTO;
import com.medvet.modules.student.dto.response.SimulatedSemesterDTO;
import com.medvet.modules.student.infrastructure.repository.StudentRepository;
import com.medvet.modules.student.infrastructure.repository.StudentSubjectRepository;
import com.medvet.modules.subject.domain.entity.Subject;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;
import com.medvet.modules.subject.infrastructure.mapper.ISubjectMapper;
import com.medvet.modules.subject.infrastructure.repository.SubjectRepository;
import com.medvet.shared.exception.ValidationException;

class SimulationServiceTest {

    private StudentRepository studentRepository;
    private StudentSubjectRepository studentSubjectRepository;
    private SubjectRepository subjectRepository;
    private ISubjectMapper subjectMapper;
    private SimulationService simulationService;

    private Student student;
    private Subject subject1;
    private Subject subject2;
    private Subject subject3;

    @BeforeEach
    void setUp() {
        studentRepository = mock(StudentRepository.class);
        studentSubjectRepository = mock(StudentSubjectRepository.class);
        subjectRepository = mock(SubjectRepository.class);
        subjectMapper = mock(ISubjectMapper.class);

        simulationService = new SimulationService(
                studentRepository,
                studentSubjectRepository,
                subjectRepository,
                subjectMapper
        );

        student = new Student("João Aluno", "joao@email.com", "senha123", LocalDate.now(), LocalDateTime.now());
        student.setId(1L);

        // Subject 1: Credits 4, Semester 1, no prereqs
        subject1 = new Subject(101, "Anatomia I", 60, 1, false, 4, LocalDate.now(), LocalDateTime.now());
        subject1.setId(101L);

        // Subject 2: Credits 6, Semester 2, prereq: Subject 1
        subject2 = new Subject(102, "Anatomia II", 90, 2, false, 6, LocalDate.now(), LocalDateTime.now());
        subject2.setId(102L);
        subject2.addPrerequisite(subject1);

        // Subject 3: Credits 4, Semester 2, no prereqs
        subject3 = new Subject(103, "Bioquímica", 60, 2, false, 4, LocalDate.now(), LocalDateTime.now());
        subject3.setId(103L);

        when(subjectMapper.toResponseDTO(any(Subject.class))).thenAnswer(invocation -> {
            Subject s = invocation.getArgument(0);
            return new SubjectResponseDTO(s.getId(), s.getCode(), s.getName(), s.getWorkload(), s.getSemester(), s.getOptative(), s.getCredits(), null, null, null);
        });
    }

    @Test
    void getEligibleSubjects_ShouldReturnSubjectsWithMetPrerequisitesAndNotCompletedOrEnrolled() {
        // Arrange
        when(studentRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));
        when(subjectRepository.findAll()).thenReturn(Arrays.asList(subject1, subject2, subject3));
        
        // Student completed Subject 1
        StudentSubject ss1 = new StudentSubject(student, subject1, EnrollmentStatus.CONCLUIDA);
        when(studentSubjectRepository.findByStudentId(student.getId())).thenReturn(Collections.singletonList(ss1));

        // Act
        List<SubjectResponseDTO> eligible = simulationService.getEligibleSubjects("joao@email.com");

        // Assert: Subject 1 is completed (not eligible). Subject 2 and 3 are eligible.
        assertNotNull(eligible);
        assertEquals(2, eligible.size());
        assertEquals("Anatomia II", eligible.get(0).name());
        assertEquals("Bioquímica", eligible.get(1).name());
    }

    @Test
    void simulateSemesters_WithLessCreditsThan12_ShouldThrowValidationException() {
        // Arrange
        when(studentRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));
        when(subjectRepository.findAllById(Collections.singletonList(101L))).thenReturn(Collections.singletonList(subject1));

        // Act & Assert (Subject 1 has only 4 credits, which is < 12)
        ValidationException exception = assertThrows(ValidationException.class, () ->
                simulationService.simulateSemesters("joao@email.com", Collections.singletonList(101L), false)
        );
        assertTrue(exception.getMessage().contains("mínimo 12 créditos"));
    }

    @Test
    void simulateSemesters_WithPrerequisitesNotMet_ShouldThrowValidationException() {
        // Arrange
        when(studentRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));
        
        // Subject 2 requires Subject 1. Student has not completed Subject 1.
        // We select Subject 2 and Subject 3 (total credits = 6 + 4 = 10, let's make it >= 12 to bypass credits check)
        subject2.setCredits(8); // Now credits = 8 + 4 = 12
        when(subjectRepository.findAllById(Arrays.asList(102L, 103L))).thenReturn(Arrays.asList(subject2, subject3));
        when(studentSubjectRepository.findByStudentId(student.getId())).thenReturn(Collections.emptyList());

        // Act & Assert
        ValidationException exception = assertThrows(ValidationException.class, () ->
                simulationService.simulateSemesters("joao@email.com", Arrays.asList(102L, 103L), false)
        );
        assertTrue(exception.getMessage().contains("necessita do pré-requisito 'Anatomia I'"));
    }

    @Test
    void simulateSemesters_WithCursandoSubjects_ShouldAppearInFirstSemesterBeforeSelected() {
        // Arrange
        when(studentRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));
        
        // Student is cursando Subject 1 (4 credits)
        StudentSubject ss1 = new StudentSubject(student, subject1, EnrollmentStatus.CURSANDO);
        when(studentSubjectRepository.findByStudentId(student.getId())).thenReturn(Collections.singletonList(ss1));

        // We select Subject 2 and Subject 3 (total credits = 6 + 4 = 10, let's make it >= 12 to bypass check)
        subject2.setCredits(8); // Now credits = 8 + 4 = 12
        when(subjectRepository.findAllById(Arrays.asList(102L, 103L))).thenReturn(Arrays.asList(subject2, subject3));
        when(subjectRepository.findAll()).thenReturn(Arrays.asList(subject1, subject2, subject3));

        // Act
        SimulationResponseDTO response = simulationService.simulateSemesters("joao@email.com", Arrays.asList(102L, 103L), false);

        // Assert
        assertNotNull(response);
        assertFalse(response.semesters().isEmpty());
        
        // First semester should be 2026/2 containing Subject 1 (Anatomia I)
        SimulatedSemesterDTO firstSem = response.semesters().get(0);
        assertEquals("2026/2", firstSem.semesterLabel());
        assertEquals(1, firstSem.subjects().size());
        assertEquals("Anatomia I", firstSem.subjects().get(0).name());

        // Second semester should be 2027/1 containing the selected subjects
        SimulatedSemesterDTO secondSem = response.semesters().get(1);
        assertEquals("2027/1", secondSem.semesterLabel());
        assertEquals(2, secondSem.subjects().size());
    }
}
