package com.medvet.modules.student.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.medvet.modules.student.domain.entity.Student;
import com.medvet.modules.student.dto.response.StudentResponseDTO;
import com.medvet.modules.student.infrastructure.mapper.IStudentMapper;
import com.medvet.modules.student.infrastructure.repository.StudentRepository;

import com.medvet.shared.exception.EntityNotFoundException;
import com.medvet.shared.exception.ValidationException;
import com.medvet.shared.service.EmailService;

class StudentServiceTest {

    private StudentRepository repository;
    private IStudentMapper mapper;
    private ObjectProvider<PasswordEncoder> passwordEncoderProvider;
    private EmailService emailService;
    private com.medvet.shared.service.SecureTokenService secureTokenService;
    private com.medvet.shared.service.CooldownService cooldownService;
    private StudentService studentService;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        repository = mock(StudentRepository.class);
        mapper = mock(IStudentMapper.class);
        passwordEncoderProvider = mock(ObjectProvider.class);
        emailService = mock(EmailService.class);
        secureTokenService = mock(com.medvet.shared.service.SecureTokenService.class);
        cooldownService = mock(com.medvet.shared.service.CooldownService.class);

        studentService = new StudentService(
                repository,
                mapper,
                passwordEncoderProvider,
                emailService,
                secureTokenService,
                cooldownService
        );
    }

    @Test
    void updateName_ShouldUpdateNameAndUpdatedAt_WhenNameIsValid() {
        // Arrange
        Long studentId = 1L;
        String oldName = "João Antigo";
        String newName = "João Novo";
        
        Student student = new Student(oldName, "joao@email.com", "senha123", LocalDate.now(), LocalDateTime.now().minusDays(1));
        student.setId(studentId);

        when(repository.findById(studentId)).thenReturn(Optional.of(student));
        when(repository.save(any(Student.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(mapper.toResponseDTO(any(Student.class))).thenAnswer(invocation -> {
            Student s = invocation.getArgument(0);
            return new StudentResponseDTO(s.getId(), s.getName(), s.getEmail(), s.getCreated_at());
        });

        // Act
        StudentResponseDTO response = studentService.updateName(studentId, "  " + newName + "  ");

        // Assert
        assertNotNull(response);
        assertEquals(newName, response.name());
        assertEquals(newName, student.getName());
        assertTrue(student.getUpdated_at().isAfter(LocalDateTime.now().minusSeconds(5)));
        verify(repository, times(1)).findById(studentId);
        verify(repository, times(1)).save(student);
    }

    @Test
    void updateName_ShouldThrowValidationException_WhenNameIsNull() {
        // Act & Assert
        ValidationException exception = assertThrows(ValidationException.class, () ->
                studentService.updateName(1L, null)
        );
        assertEquals("O nome não pode ser nulo ou vazio.", exception.getMessage());
        verify(repository, never()).findById(anyLong());
        verify(repository, never()).save(any(Student.class));
    }

    @Test
    void updateName_ShouldThrowValidationException_WhenNameIsEmpty() {
        // Act & Assert
        ValidationException exception = assertThrows(ValidationException.class, () ->
                studentService.updateName(1L, "")
        );
        assertEquals("O nome não pode ser nulo ou vazio.", exception.getMessage());
        verify(repository, never()).findById(anyLong());
        verify(repository, never()).save(any(Student.class));
    }

    @Test
    void updateName_ShouldThrowValidationException_WhenNameIsBlank() {
        // Act & Assert
        ValidationException exception = assertThrows(ValidationException.class, () ->
                studentService.updateName(1L, "    ")
        );
        assertEquals("O nome não pode ser nulo ou vazio.", exception.getMessage());
        verify(repository, never()).findById(anyLong());
        verify(repository, never()).save(any(Student.class));
    }

    @Test
    void updateName_ShouldThrowEntityNotFoundException_WhenStudentDoesNotExist() {
        // Arrange
        Long studentId = 1L;
        when(repository.findById(studentId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(EntityNotFoundException.class, () ->
                studentService.updateName(studentId, "João Novo")
        );
        verify(repository, times(1)).findById(studentId);
        verify(repository, never()).save(any(Student.class));
    }
}
