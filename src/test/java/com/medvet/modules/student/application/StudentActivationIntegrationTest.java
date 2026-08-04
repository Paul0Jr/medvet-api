package com.medvet.modules.student.application;

import com.medvet.modules.student.domain.entity.Student;
import com.medvet.modules.student.dto.request.StudentRequestDTO;
import com.medvet.modules.student.dto.response.StudentResponseDTO;
import com.medvet.modules.student.infrastructure.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
public class StudentActivationIntegrationTest {

    @Autowired
    private StudentService studentService;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private com.medvet.shared.service.SecureTokenService secureTokenService;

    @Test
    public void testCompleteRegistrationAndActivationFlow() {
        // 1. Limpar banco para o teste
        studentRepository.deleteAll();

        // 2. Cadastrar novo estudante
        StudentRequestDTO dto = new StudentRequestDTO(
                "Teste Integracao",
                "integration@test.com",
                "senha12345"
        );

        StudentResponseDTO response = studentService.create(dto);
        assertNotNull(response);

        // 3. Verificar que foi salvo como inativo no banco
        Optional<Student> studentOpt = studentRepository.findByEmail("integration@test.com");
        assertTrue(studentOpt.isPresent());
        Student student = studentOpt.get();
        assertFalse(student.isActive());

        // 4. Gerar o token de confirmação real
        long expiryEpoch = java.time.Instant.now().plus(15, java.time.temporal.ChronoUnit.MINUTES).getEpochSecond();
        com.medvet.shared.service.SecureTokenService.TokenPayload payload = 
            new com.medvet.shared.service.SecureTokenService.TokenPayload(
                student.getEmail(),
                student.getName(),
                student.getPassword(),
                expiryEpoch
            );

        String token = secureTokenService.generateToken(payload);
        assertNotNull(token);

        // 5. Chamar a ativação de conta real
        boolean activated = studentService.activateAccount(token);
        assertTrue(activated);

        // 6. Verificar se o status no banco de dados passou para ativo
        Optional<Student> activatedStudentOpt = studentRepository.findByEmail("integration@test.com");
        assertTrue(activatedStudentOpt.isPresent());
        assertTrue(activatedStudentOpt.get().isActive());
    }
}
