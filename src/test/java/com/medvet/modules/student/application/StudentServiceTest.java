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
import com.medvet.modules.student.dto.request.StudentRequestDTO;
import com.medvet.modules.student.dto.response.StudentResponseDTO;
import com.medvet.modules.student.infrastructure.mapper.IStudentMapper;
import com.medvet.modules.student.infrastructure.repository.StudentRepository;

import com.medvet.shared.exception.EntityNotFoundException;
import com.medvet.shared.exception.ValidationException;
import com.medvet.shared.exception.DuplicateEntityException;
import com.medvet.shared.service.EmailService;
import com.medvet.shared.service.SecureTokenService.TokenPayload;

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

    @Test
    void create_ShouldThrowDuplicateEntityException_WhenActiveStudentExists() {
        // Arrange
        StudentRequestDTO dto = new StudentRequestDTO("João", "joao@email.com", "senha12345");
        Student activeStudent = new Student("João", "joao@email.com", "senha12345", LocalDate.now(), LocalDateTime.now());
        activeStudent.setActive(true);
        when(repository.findByEmail("joao@email.com")).thenReturn(Optional.of(activeStudent));

        // Act & Assert
        assertThrows(DuplicateEntityException.class, () -> studentService.create(dto));
        verify(repository, never()).save(any(Student.class));
    }

    @Test
    void create_ShouldUpdateNameAndPassword_WhenInactiveStudentExistsAndNotBlocked() {
        // Arrange
        StudentRequestDTO dto = new StudentRequestDTO("João Novo", "joao@email.com", "senhaNova123");
        Student inactiveStudent = new Student("João Antigo", "joao@email.com", "senhaVelha", LocalDate.now(), LocalDateTime.now());
        inactiveStudent.setActive(false);
        when(repository.findByEmail("joao@email.com")).thenReturn(Optional.of(inactiveStudent));
        when(cooldownService.isBlocked("register:joao@email.com")).thenReturn(false);
        
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(passwordEncoderProvider.getIfAvailable()).thenReturn(encoder);
        when(encoder.encode("senhaNova123")).thenReturn("senhaNovaCriptografada");
        
        when(repository.save(any(Student.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(secureTokenService.generateToken(any())).thenReturn("token123");

        // Act
        studentService.create(dto);

        // Assert
        assertEquals("João Novo", inactiveStudent.getName());
        assertEquals("senhaNovaCriptografada", inactiveStudent.getPassword());
        verify(repository, times(1)).save(inactiveStudent);
        verify(emailService, times(1)).sendVerificationEmail("joao@email.com", "token123");
        verify(cooldownService, times(1)).addCooldown("register:joao@email.com", 60);
    }

    @Test
    void create_ShouldThrowValidationException_WhenInactiveStudentExistsAndBlocked() {
        // Arrange
        StudentRequestDTO dto = new StudentRequestDTO("João Novo", "joao@email.com", "senhaNova123");
        Student inactiveStudent = new Student("João Antigo", "joao@email.com", "senhaVelha", LocalDate.now(), LocalDateTime.now());
        inactiveStudent.setActive(false);
        when(repository.findByEmail("joao@email.com")).thenReturn(Optional.of(inactiveStudent));
        when(cooldownService.isBlocked("register:joao@email.com")).thenReturn(true);
        when(cooldownService.getRemainingSeconds("register:joao@email.com")).thenReturn(45L);

        // Act & Assert
        ValidationException ex = assertThrows(ValidationException.class, () -> studentService.create(dto));
        assertTrue(ex.getMessage().contains("45 segundos"));
        verify(repository, never()).save(any(Student.class));
    }

    @Test
    void create_ShouldSaveNewInactiveStudent_WhenStudentDoesNotExist() {
        // Arrange
        StudentRequestDTO dto = new StudentRequestDTO("João", "joao@email.com", "senha12345");
        when(repository.findByEmail("joao@email.com")).thenReturn(Optional.empty());
        when(cooldownService.isBlocked("register:joao@email.com")).thenReturn(false);

        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(passwordEncoderProvider.getIfAvailable()).thenReturn(encoder);
        when(encoder.encode("senha12345")).thenReturn("senhaCripto");

        when(repository.save(any(Student.class))).thenAnswer(invocation -> {
            Student s = invocation.getArgument(0);
            s.setId(10L);
            return s;
        });
        when(secureTokenService.generateToken(any())).thenReturn("token123");
        when(mapper.toResponseDTO(any(Student.class))).thenAnswer(inv -> {
            Student s = inv.getArgument(0);
            return new StudentResponseDTO(s.getId(), s.getName(), s.getEmail(), s.getCreated_at());
        });

        // Act
        StudentResponseDTO res = studentService.create(dto);

        // Assert
        assertNotNull(res);
        assertEquals(10L, res.id());
        verify(repository, times(1)).save(any(Student.class));
        verify(emailService, times(1)).sendVerificationEmail("joao@email.com", "token123");
        verify(cooldownService, times(1)).addCooldown("register:joao@email.com", 60);
    }

    @Test
    void activateAccount_ShouldThrowValidationException_WhenTokenIsInvalid() {
        // Arrange
        when(secureTokenService.parseToken("invalid")).thenReturn(null);

        // Act & Assert
        ValidationException ex = assertThrows(ValidationException.class, () -> studentService.activateAccount("invalid"));
        assertEquals("Token de ativação inválido.", ex.getMessage());
    }

    @Test
    void activateAccount_ShouldThrowValidationException_WhenEmailIsBlocked() {
        // Arrange
        TokenPayload payload = new TokenPayload("joao@email.com", "João", "senha", 123456789L);
        when(secureTokenService.parseToken("token")).thenReturn(payload);
        when(cooldownService.isBlocked("block:joao@email.com")).thenReturn(true);

        // Act & Assert
        ValidationException ex = assertThrows(ValidationException.class, () -> studentService.activateAccount("token"));
        assertTrue(ex.getMessage().contains("bloqueado"));
    }

    @Test
    void activateAccount_ShouldIncrementFailedAttemptsAndThrowExpiredException_WhenTokenIsExpired() {
        // Arrange
        TokenPayload payload = new TokenPayload("joao@email.com", "João", "senha", 0L); // expired
        when(secureTokenService.parseToken("token")).thenReturn(payload);
        when(cooldownService.isBlocked("block:joao@email.com")).thenReturn(false);
        when(cooldownService.getFailedAttempts("joao@email.com")).thenReturn(3);

        // Act & Assert
        ValidationException ex = assertThrows(ValidationException.class, () -> studentService.activateAccount("token"));
        assertEquals("O token de ativação está expirado.", ex.getMessage());
        verify(cooldownService, times(1)).incrementFailedAttempts("joao@email.com");
        verify(cooldownService, never()).addCooldown(eq("block:joao@email.com"), anyInt());
    }

    @Test
    void activateAccount_ShouldBlockEmail_WhenTokenIsExpiredAndFailedAttemptsReaches5() {
        // Arrange
        TokenPayload payload = new TokenPayload("joao@email.com", "João", "senha", 0L); // expired
        when(secureTokenService.parseToken("token")).thenReturn(payload);
        when(cooldownService.isBlocked("block:joao@email.com")).thenReturn(false);
        when(cooldownService.getFailedAttempts("joao@email.com")).thenReturn(5); // 5 attempts

        // Act & Assert
        ValidationException ex = assertThrows(ValidationException.class, () -> studentService.activateAccount("token"));
        assertEquals("O token de ativação está expirado.", ex.getMessage());
        verify(cooldownService, times(1)).incrementFailedAttempts("joao@email.com");
        verify(cooldownService, times(1)).addCooldown("block:joao@email.com", 15 * 60);
    }

    @Test
    void activateAccount_ShouldActivateStudentAndResetFailedAttempts_WhenTokenIsValid() {
        // Arrange
        TokenPayload payload = new TokenPayload("joao@email.com", "João", "senha", System.currentTimeMillis() / 1000 + 1000);
        when(secureTokenService.parseToken("token")).thenReturn(payload);
        when(cooldownService.isBlocked("block:joao@email.com")).thenReturn(false);

        Student student = new Student("João", "joao@email.com", "senha", LocalDate.now(), LocalDateTime.now());
        student.setActive(false);
        when(repository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));
        when(repository.saveAndFlush(any(Student.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        boolean res = studentService.activateAccount("token");

        // Assert
        assertTrue(res);
        assertTrue(student.isActive());
        verify(repository, times(1)).saveAndFlush(student);
        verify(cooldownService, times(1)).resetFailedAttempts("joao@email.com");
    }

    @Test
    void resendVerificationEmail_ShouldThrowValidationException_WhenEmailIsNullOrEmpty() {
        assertThrows(ValidationException.class, () -> studentService.resendVerificationEmail(null));
        assertThrows(ValidationException.class, () -> studentService.resendVerificationEmail(""));
    }

    @Test
    void resendVerificationEmail_ShouldThrowEntityNotFoundException_WhenStudentDoesNotExist() {
        when(repository.findByEmail("joao@email.com")).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> studentService.resendVerificationEmail("joao@email.com"));
    }

    @Test
    void resendVerificationEmail_ShouldThrowValidationException_WhenStudentIsAlreadyActive() {
        Student student = new Student("João", "joao@email.com", "senha", LocalDate.now(), LocalDateTime.now());
        student.setActive(true);
        when(repository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));
        assertThrows(ValidationException.class, () -> studentService.resendVerificationEmail("joao@email.com"));
    }

    @Test
    void resendVerificationEmail_ShouldThrowValidationException_WhenCooldownIsBlocked() {
        Student student = new Student("João", "joao@email.com", "senha", LocalDate.now(), LocalDateTime.now());
        student.setActive(false);
        when(repository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));
        when(cooldownService.isBlocked("resend:joao@email.com")).thenReturn(true);
        when(cooldownService.getRemainingSeconds("resend:joao@email.com")).thenReturn(30L);

        ValidationException ex = assertThrows(ValidationException.class, () -> studentService.resendVerificationEmail("joao@email.com"));
        assertTrue(ex.getMessage().contains("30 segundos"));
    }

    @Test
    void resendVerificationEmail_ShouldSendEmailAndSetCooldown_WhenNotBlocked() {
        Student student = new Student("João", "joao@email.com", "senha", LocalDate.now(), LocalDateTime.now());
        student.setActive(false);
        when(repository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));
        when(cooldownService.isBlocked("resend:joao@email.com")).thenReturn(false);
        when(secureTokenService.generateToken(any())).thenReturn("token123");

        studentService.resendVerificationEmail("joao@email.com");

        verify(emailService, times(1)).sendVerificationEmail("joao@email.com", "token123");
        verify(cooldownService, times(1)).addCooldown("resend:joao@email.com", 60);
    }
}
