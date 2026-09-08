package com.medvet.modules.student.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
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
                subjectMapper,
                Clock.fixed(Instant.parse("2026-09-08T12:00:00Z"), ZoneOffset.UTC)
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
    void simulateSemesters_WithMoreCreditsThan36_ShouldThrowValidationException() {
        // Arrange
        when(studentRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));
        subject3.setCredits(40);
        when(subjectRepository.findAllById(Collections.singletonList(103L))).thenReturn(Collections.singletonList(subject3));

        // Act & Assert
        ValidationException exception = assertThrows(ValidationException.class, () ->
                simulationService.simulateSemesters("joao@email.com", Collections.singletonList(103L), false)
        );
        assertTrue(exception.getMessage().contains("não pode conter mais de 36 créditos"));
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

    @Test
    void simulateSemesters_StudentAlreadyHasSixOrMoreOptativeCredits_ShouldNotProjectMoreOptatives() {
        // Arrange
        when(studentRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));

        // Create optative subjects
        Subject opt1 = new Subject(201, "Optativa 1", 60, 1, true, 4, LocalDate.now(), LocalDateTime.now());
        opt1.setId(201L);
        Subject opt2 = new Subject(202, "Optativa 2", 60, 1, true, 4, LocalDate.now(), LocalDateTime.now());
        opt2.setId(202L);
        Subject opt3 = new Subject(203, "Optativa 3", 60, 1, true, 4, LocalDate.now(), LocalDateTime.now());
        opt3.setId(203L);

        // Student completed opt1 and opt2 (total 8 credits of optatives)
        StudentSubject ssOpt1 = new StudentSubject(student, opt1, EnrollmentStatus.CONCLUIDA);
        StudentSubject ssOpt2 = new StudentSubject(student, opt2, EnrollmentStatus.CONCLUIDA);
        
        // Also student has completed subject1 (4 credits)
        StudentSubject ss1 = new StudentSubject(student, subject1, EnrollmentStatus.CONCLUIDA);
        
        when(studentSubjectRepository.findByStudentId(student.getId()))
                .thenReturn(Arrays.asList(ssOpt1, ssOpt2, ss1));

        // Selected subjects for simulation must be at least 12 credits.
        // Let's use subject2 (8 credits) and subject3 (4 credits) -> 12 credits.
        subject2.setCredits(8);
        when(subjectRepository.findAllById(Arrays.asList(102L, 103L)))
                .thenReturn(Arrays.asList(subject2, subject3));

        // All subjects in DB
        when(subjectRepository.findAll())
                .thenReturn(Arrays.asList(subject1, subject2, subject3, opt1, opt2, opt3));

        // Act - distributeOptatives = true (doesn't matter since we already have >= 6 credits)
        SimulationResponseDTO response = simulationService.simulateSemesters("joao@email.com", Arrays.asList(102L, 103L), true);

        // Assert
        assertNotNull(response);
        assertEquals(1, response.semesters().size());
        SimulatedSemesterDTO selectedSem = response.semesters().get(0);
        assertEquals(2, selectedSem.subjects().size());
        
        // Verify opt3 is NOT in any of the simulated semesters
        boolean containsOpt3 = response.semesters().stream()
                .flatMap(sem -> sem.subjects().stream())
                .anyMatch(s -> s.id().equals(203L));
        assertFalse(containsOpt3);
    }

    @Test
    void simulateSemesters_StudentHasLessThanSixOptativeCredits_ShouldProjectOptativesUpToAtLeastSixCredits_NoDistribute() {
        // Arrange
        when(studentRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));

        // Create optative subjects
        Subject opt1 = new Subject(201, "Optativa 1", 60, 1, true, 4, LocalDate.now(), LocalDateTime.now());
        opt1.setId(201L);
        Subject opt2 = new Subject(202, "Optativa 2", 60, 1, true, 4, LocalDate.now(), LocalDateTime.now());
        opt2.setId(202L);
        Subject opt3 = new Subject(203, "Optativa 3", 60, 1, true, 4, LocalDate.now(), LocalDateTime.now());
        opt3.setId(203L);

        // Student completed subject1 (mandatory, 4 credits)
        StudentSubject ss1 = new StudentSubject(student, subject1, EnrollmentStatus.CONCLUIDA);
        when(studentSubjectRepository.findByStudentId(student.getId())).thenReturn(Collections.singletonList(ss1));

        // Selected subjects (12 credits)
        subject2.setCredits(8);
        when(subjectRepository.findAllById(Arrays.asList(102L, 103L)))
                .thenReturn(Arrays.asList(subject2, subject3));

        // All subjects in DB
        when(subjectRepository.findAll())
                .thenReturn(Arrays.asList(subject1, subject2, subject3, opt1, opt2, opt3));

        // Act - distributeOptatives = false
        SimulationResponseDTO response = simulationService.simulateSemesters("joao@email.com", Arrays.asList(102L, 103L), false);

        // Assert
        assertNotNull(response);
        assertEquals(2, response.semesters().size());
        
        SimulatedSemesterDTO secondSem = response.semesters().get(1);
        assertEquals(2, secondSem.subjects().size());
        assertTrue(secondSem.subjects().stream().anyMatch(s -> s.id().equals(201L))); // opt1
        assertTrue(secondSem.subjects().stream().anyMatch(s -> s.id().equals(202L))); // opt2
        assertFalse(secondSem.subjects().stream().anyMatch(s -> s.id().equals(203L))); // opt3
    }

    @Test
    void simulateSemesters_StudentHasLessThanSixOptativeCredits_ShouldProjectOptativesUpToAtLeastSixCredits_WithDistribute() {
        // Arrange
        when(studentRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));

        // Create optative subjects
        Subject opt1 = new Subject(201, "Optativa 1", 60, 1, true, 4, LocalDate.now(), LocalDateTime.now());
        opt1.setId(201L);
        Subject opt2 = new Subject(202, "Optativa 2", 60, 1, true, 4, LocalDate.now(), LocalDateTime.now());
        opt2.setId(202L);
        Subject opt3 = new Subject(203, "Optativa 3", 60, 1, true, 4, LocalDate.now(), LocalDateTime.now());
        opt3.setId(203L);

        // Student completed subject1 (mandatory, 4 credits)
        StudentSubject ss1 = new StudentSubject(student, subject1, EnrollmentStatus.CONCLUIDA);
        when(studentSubjectRepository.findByStudentId(student.getId())).thenReturn(Collections.singletonList(ss1));

        // Selected subjects (12 credits)
        subject3.setCredits(12);
        when(subjectRepository.findAllById(Collections.singletonList(103L)))
                .thenReturn(Collections.singletonList(subject3));

        // All subjects in DB
        when(subjectRepository.findAll())
                .thenReturn(Arrays.asList(subject1, subject2, subject3, opt1, opt2, opt3));

        // Act - distributeOptatives = true
        SimulationResponseDTO response = simulationService.simulateSemesters("joao@email.com", Collections.singletonList(103L), true);

        // Assert
        assertNotNull(response);
        assertEquals(3, response.semesters().size());
        
        SimulatedSemesterDTO secondSem = response.semesters().get(1);
        assertTrue(secondSem.subjects().stream().anyMatch(s -> s.id().equals(102L))); // subject2
        assertTrue(secondSem.subjects().stream().anyMatch(s -> s.id().equals(201L))); // opt1
        
        SimulatedSemesterDTO thirdSem = response.semesters().get(2);
        assertTrue(thirdSem.subjects().stream().anyMatch(s -> s.id().equals(202L))); // opt2
        
        boolean containsOpt3 = response.semesters().stream()
                .flatMap(sem -> sem.subjects().stream())
                .anyMatch(s -> s.id().equals(203L));
        assertFalse(containsOpt3);
    }
}
