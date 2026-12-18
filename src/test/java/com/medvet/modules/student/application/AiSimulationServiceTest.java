package com.medvet.modules.student.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.medvet.modules.student.domain.entity.EnrollmentStatus;
import com.medvet.modules.student.domain.entity.Student;
import com.medvet.modules.student.domain.entity.StudentSubject;
import com.medvet.modules.student.dto.request.AiSimulationRequestDTO;
import com.medvet.modules.student.dto.response.AiSimulationResponseDTO;
import com.medvet.modules.student.dto.response.SimulatedSemesterDTO;
import com.medvet.modules.student.infrastructure.repository.StudentRepository;
import com.medvet.modules.student.infrastructure.repository.StudentSubjectRepository;
import com.medvet.modules.subject.domain.entity.Subject;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;
import com.medvet.modules.subject.infrastructure.mapper.ISubjectMapper;
import com.medvet.modules.subject.infrastructure.repository.SubjectRepository;
import com.medvet.shared.exception.ValidationException;
import com.medvet.shared.service.IStructuredLlmClient;

class AiSimulationServiceTest {

    private StudentRepository studentRepository;
    private StudentSubjectRepository studentSubjectRepository;
    private SubjectRepository subjectRepository;
    private ISubjectMapper subjectMapper;
    private IStructuredLlmClient llmClient;
    private AiSimulationService aiSimulationService;

    private Student student;
    private Subject anatomia1;
    private Subject bioquimica;
    private Subject anatomia2;
    private Subject optativa1;

    @BeforeEach
    void setUp() {
        studentRepository = mock(StudentRepository.class);
        studentSubjectRepository = mock(StudentSubjectRepository.class);
        subjectRepository = mock(SubjectRepository.class);
        subjectMapper = mock(ISubjectMapper.class);
        llmClient = mock(IStructuredLlmClient.class);

        aiSimulationService = new AiSimulationService(
                studentRepository,
                studentSubjectRepository,
                subjectRepository,
                subjectMapper,
                llmClient,
                Clock.fixed(Instant.parse("2026-09-08T12:00:00Z"), ZoneOffset.UTC)
        );

        student = new Student("João Aluno", "joao@email.com", "senha123", LocalDate.now(), LocalDateTime.now());
        student.setId(1L);

        anatomia1 = new Subject(101, "Anatomia I", 90, 1, false, 6, LocalDate.now(), LocalDateTime.now());
        anatomia1.setId(101L);

        bioquimica = new Subject(102, "Bioquímica", 90, 1, false, 6, LocalDate.now(), LocalDateTime.now());
        bioquimica.setId(102L);

        anatomia2 = new Subject(201, "Anatomia II", 90, 2, false, 6, LocalDate.now(), LocalDateTime.now());
        anatomia2.setId(201L);
        anatomia2.addPrerequisite(anatomia1);

        optativa1 = new Subject(301, "Clínica de Pequenos Animais", 90, 3, true, 6, LocalDate.now(), LocalDateTime.now());
        optativa1.setId(301L);

        when(subjectMapper.toResponseDTO(any(Subject.class))).thenAnswer(invocation -> {
            Subject s = invocation.getArgument(0);
            return new SubjectResponseDTO(
                    s.getId(),
                    s.getCode(),
                    s.getName(),
                    s.getWorkload(),
                    s.getSemester(),
                    s.getOptative(),
                    s.getCredits(),
                    null,
                    null,
                    null
            );
        });
    }

    @Test
    void simulateWithAi_WithValidLlmPlan_ShouldReturnValidatedPlan() {
        when(studentRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));
        when(subjectRepository.findAllForSimulation()).thenReturn(List.of(anatomia1, bioquimica, anatomia2, optativa1));
        when(studentSubjectRepository.findByStudentId(1L)).thenReturn(Collections.emptyList());
        when(llmClient.isConfigured()).thenReturn(true);

        String validJson = """
                {
                  "overallStrategy": "Priorizar pré-requisitos no primeiro semestre.",
                  "semesters": [
                    {
                      "semesterLabel": "2027/1",
                      "subjectIds": [101, 102],
                      "rationale": "Base obrigatória e destrava Anatomia II."
                    },
                    {
                      "semesterLabel": "2027/2",
                      "subjectIds": [201, 301],
                      "rationale": "Continuidade de Anatomia e integralização de optativas."
                    }
                  ],
                  "warnings": []
                }
                """;
        when(llmClient.generateStructuredJson(anyString(), anyString(), any())).thenReturn(validJson);

        AiSimulationRequestDTO request = new AiSimulationRequestDTO(12, true, List.of(101L), "Foco em pequenos animais");
        AiSimulationResponseDTO response = aiSimulationService.simulateWithAi("joao@email.com", request);

        assertFalse(response.usedFallback());
        assertEquals("2027/2", response.estimatedCompletionSemester());
        assertEquals(2, response.semesters().size());
        assertEquals("2027/1", response.semesters().get(0).semesterLabel());
        assertEquals(12, response.semesters().get(0).totalCredits());
        assertEquals("Base obrigatória e destrava Anatomia II.", response.semesterRationales().get("2027/1"));
    }

    @Test
    void simulateWithAi_WhenFirstAttemptViolatesPrerequisite_ShouldRetryAndRecover() {
        when(studentRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));
        when(subjectRepository.findAllForSimulation()).thenReturn(List.of(anatomia1, bioquimica, anatomia2, optativa1));
        when(studentSubjectRepository.findByStudentId(1L)).thenReturn(Collections.emptyList());
        when(llmClient.isConfigured()).thenReturn(true);

        String invalidFirstAttempt = """
                {
                  "overallStrategy": "Tentativa inválida",
                  "semesters": [
                    {
                      "semesterLabel": "2027/1",
                      "subjectIds": [201, 102],
                      "rationale": "Alocou Anatomia II antes de Anatomia I."
                    }
                  ],
                  "warnings": []
                }
                """;
        String correctedSecondAttempt = """
                {
                  "overallStrategy": "Corrigido",
                  "semesters": [
                    {
                      "semesterLabel": "2027/1",
                      "subjectIds": [101, 102],
                      "rationale": "Base corrigida."
                    },
                    {
                      "semesterLabel": "2027/2",
                      "subjectIds": [201, 301],
                      "rationale": "Sequência válida."
                    }
                  ],
                  "warnings": []
                }
                """;

        when(llmClient.generateStructuredJson(anyString(), anyString(), any()))
                .thenReturn(invalidFirstAttempt)
                .thenReturn(correctedSecondAttempt);

        AiSimulationResponseDTO response = aiSimulationService.simulateWithAi(
                "joao@email.com",
                new AiSimulationRequestDTO(12, false, List.of(), null)
        );

        assertFalse(response.usedFallback());
        assertEquals("2027/2", response.estimatedCompletionSemester());
        verify(llmClient, times(2)).generateStructuredJson(anyString(), anyString(), any());
    }

    @Test
    void simulateWithAi_WhenLlmNotConfigured_ShouldFailWithoutFallback() {
        when(studentRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));
        when(subjectRepository.findAllForSimulation()).thenReturn(List.of(anatomia1, bioquimica, anatomia2, optativa1));
        when(studentSubjectRepository.findByStudentId(1L)).thenReturn(Collections.emptyList());
        when(llmClient.isConfigured()).thenReturn(false);

        IStructuredLlmClient.LlmIntegrationException exception = assertThrows(
                IStructuredLlmClient.LlmIntegrationException.class,
                () -> aiSimulationService.simulateWithAi(
                        "joao@email.com",
                        new AiSimulationRequestDTO(12, false, List.of(), null)
                )
        );

        assertTrue(exception.getMessage().contains("não está configurado"));
        verify(llmClient, never()).generateStructuredJson(anyString(), anyString(), any());
    }

    @Test
    void simulateWithAi_WhenProviderFails_ShouldExposeIntegrationError() {
        when(studentRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));
        when(subjectRepository.findAllForSimulation()).thenReturn(List.of(anatomia1, bioquimica, anatomia2, optativa1));
        when(studentSubjectRepository.findByStudentId(1L)).thenReturn(Collections.emptyList());
        when(llmClient.isConfigured()).thenReturn(true);
        when(llmClient.generateStructuredJson(anyString(), anyString(), any()))
                .thenThrow(new IStructuredLlmClient.LlmIntegrationException("Falha na comunicação com o Ollama (HTTP 503)."));

        IStructuredLlmClient.LlmIntegrationException exception = assertThrows(
                IStructuredLlmClient.LlmIntegrationException.class,
                () -> aiSimulationService.simulateWithAi(
                        "joao@email.com",
                        new AiSimulationRequestDTO(12, false, List.of(), null)
                )
        );

        assertEquals("Falha na comunicação com o Ollama (HTTP 503).", exception.getMessage());
    }

    @Test
    void simulateWithAi_WhenPinnedSubjectMissingPrerequisite_ShouldThrowValidationException() {
        when(studentRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));
        when(subjectRepository.findAllForSimulation()).thenReturn(List.of(anatomia1, bioquimica, anatomia2, optativa1));
        when(studentSubjectRepository.findByStudentId(1L)).thenReturn(Collections.emptyList());

        AiSimulationRequestDTO request = new AiSimulationRequestDTO(12, false, List.of(201L), null);

        ValidationException ex = assertThrows(ValidationException.class,
                () -> aiSimulationService.simulateWithAi("joao@email.com", request));
        assertTrue(ex.getMessage().contains("pré-requisito"));
    }

    @Test
    void simulateWithAi_WithCursandoSubjects_ShouldKeepCurrentSemesterAndPlanNext() {
        when(studentRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));
        when(subjectRepository.findAllForSimulation()).thenReturn(List.of(anatomia1, bioquimica, anatomia2, optativa1));
        StudentSubject cursandoAnatomia1 = new StudentSubject(student, anatomia1, EnrollmentStatus.CURSANDO);
        when(studentSubjectRepository.findByStudentId(1L)).thenReturn(List.of(cursandoAnatomia1));
        when(llmClient.isConfigured()).thenReturn(true);

        String validJson = """
                {
                  "overallStrategy": "Considera Anatomia I em andamento.",
                  "semesters": [
                    {
                      "semesterLabel": "2027/1",
                      "subjectIds": [102, 201, 301],
                      "rationale": "Anatomia I será concluída neste período."
                    }
                  ],
                  "warnings": []
                }
                """;
        when(llmClient.generateStructuredJson(anyString(), anyString(), any())).thenReturn(validJson);

        AiSimulationResponseDTO response = aiSimulationService.simulateWithAi(
                "joao@email.com",
                new AiSimulationRequestDTO(18, true, List.of(), null)
        );

        assertFalse(response.usedFallback());
        assertEquals(2, response.semesters().size());
        assertEquals("2026/2", response.semesters().get(0).semesterLabel());
        assertEquals("2027/1", response.semesters().get(1).semesterLabel());
        assertEquals("2027/1", response.estimatedCompletionSemester());
    }
}
