package com.medvet.modules.student.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.medvet.modules.student.domain.entity.Student;
import com.medvet.modules.student.dto.request.StudentRequestDTO;
import com.medvet.modules.student.dto.response.StudentResponseDTO;
import com.medvet.modules.student.infrastructure.mapper.IStudentMapper;
import com.medvet.modules.student.infrastructure.repository.StudentRepository;
import com.medvet.shared.exception.EntityNotFoundException;
import com.medvet.shared.utils.AbstractService;

@Service
@Transactional
public class StudentService extends AbstractService<Student, StudentResponseDTO, StudentRepository>
        implements IStudentService {
    
    private final IStudentMapper mapper;
    private final ObjectProvider<PasswordEncoder> passwordEncoderProvider;
    private final com.medvet.shared.service.EmailService emailService;
    private final com.medvet.shared.service.SecureTokenService secureTokenService;
    private final com.medvet.shared.service.CooldownService cooldownService;

    public StudentService(StudentRepository repository, IStudentMapper mapper, ObjectProvider<PasswordEncoder> passwordEncoderProvider,
                          com.medvet.shared.service.EmailService emailService,
                          com.medvet.shared.service.SecureTokenService secureTokenService,
                          com.medvet.shared.service.CooldownService cooldownService) {
        super(repository, "Student");
        this.mapper = mapper;
        this.passwordEncoderProvider = passwordEncoderProvider;
        this.emailService = emailService;
        this.secureTokenService = secureTokenService;
        this.cooldownService = cooldownService;
    }

    @Override
    protected StudentResponseDTO toResponseDTO(Student student) {
        return mapper.toResponseDTO(student);
    }

    @Override
    public StudentResponseDTO findById(Long id) {
        return toResponseDTO(findEntityById(id));
    }

    @Override
    public StudentResponseDTO findByEmail(String email) {
        Student student = repository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("Aluno com email " + email + " não encontrado"));
        return mapper.toResponseDTO(student);
    }

    @Override
    public StudentResponseDTO create(StudentRequestDTO dto) {
        java.util.Optional<Student> existingStudentOpt = repository.findByEmail(dto.email());

        if (existingStudentOpt.isPresent()) {
            Student existingStudent = existingStudentOpt.get();
            if (existingStudent.isActive()) {
                throw new com.medvet.shared.exception.DuplicateEntityException("Já existe uma conta com este e-mail.");
            }

            // Inactive student registers again
            if (cooldownService.isBlocked("register:" + dto.email())) {
                long remaining = cooldownService.getRemainingSeconds("register:" + dto.email());
                throw new com.medvet.shared.exception.ValidationException(
                    "Por favor, aguarde " + remaining + " segundos para solicitar um novo link de confirmação."
                );
            }

            PasswordEncoder encoder = passwordEncoderProvider.getIfAvailable();
            if (encoder == null) {
                encoder = new BCryptPasswordEncoder();
            }
            String encryptedPassword = encoder.encode(dto.password());

            existingStudent.setName(dto.name());
            existingStudent.setPassword(encryptedPassword);
            existingStudent.setUpdated_at(java.time.LocalDateTime.now());
            Student saved = repository.save(existingStudent);

            long expiryEpoch = java.time.Instant.now().plus(15, java.time.temporal.ChronoUnit.MINUTES).getEpochSecond();
            com.medvet.shared.service.SecureTokenService.TokenPayload payload = 
                new com.medvet.shared.service.SecureTokenService.TokenPayload(
                    dto.email(),
                    dto.name(),
                    encryptedPassword,
                    expiryEpoch
                );

            String token = secureTokenService.generateToken(payload);
            emailService.sendVerificationEmail(dto.email(), token);
            cooldownService.addCooldown("register:" + dto.email(), 60);

            return toResponseDTO(saved);
        }

        // New student registering
        if (cooldownService.isBlocked("register:" + dto.email())) {
            long remaining = cooldownService.getRemainingSeconds("register:" + dto.email());
            throw new com.medvet.shared.exception.ValidationException(
                "Por favor, aguarde " + remaining + " segundos para solicitar um novo link de confirmação."
            );
        }

        PasswordEncoder encoder = passwordEncoderProvider.getIfAvailable();
        if (encoder == null) {
            encoder = new BCryptPasswordEncoder();
        }
        String encryptedPassword = encoder.encode(dto.password());

        Student student = new Student();
        student.setName(dto.name());
        student.setEmail(dto.email());
        student.setPassword(encryptedPassword);
        student.setCreated_at(java.time.LocalDate.now());
        student.setUpdated_at(java.time.LocalDateTime.now());
        student.setActive(false);
        Student saved = repository.save(student);

        long expiryEpoch = java.time.Instant.now().plus(15, java.time.temporal.ChronoUnit.MINUTES).getEpochSecond();
        com.medvet.shared.service.SecureTokenService.TokenPayload payload = 
            new com.medvet.shared.service.SecureTokenService.TokenPayload(
                dto.email(),
                dto.name(),
                encryptedPassword,
                expiryEpoch
            );

        String token = secureTokenService.generateToken(payload);
        emailService.sendVerificationEmail(dto.email(), token);
        cooldownService.addCooldown("register:" + dto.email(), 60);

        return toResponseDTO(saved);
    }

    @Override
    public StudentResponseDTO update(Long id, StudentRequestDTO dto) {
        Student student = findEntityById(id);
        mapper.updateEntity(dto, student);
        return toResponseDTO(repository.save(student));
    }

    @Override
    public StudentResponseDTO updateName(Long id, String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new com.medvet.shared.exception.ValidationException("O nome não pode ser nulo ou vazio.");
        }
        Student student = findEntityById(id);
        student.setName(name.trim());
        student.setUpdated_at(java.time.LocalDateTime.now());
        return toResponseDTO(repository.save(student));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean activateAccount(String token) {
        com.medvet.shared.service.SecureTokenService.TokenPayload payload = secureTokenService.parseToken(token);

        if (payload == null) {
            throw new com.medvet.shared.exception.ValidationException("Token de ativação inválido.");
        }

        if (cooldownService.isBlocked("block:" + payload.email())) {
            throw new com.medvet.shared.exception.ValidationException(
                "E-mail bloqueado por excesso de tentativas falhas. Tente novamente mais tarde."
            );
        }

        if (payload.isExpired()) {
            cooldownService.incrementFailedAttempts(payload.email());
            int failed = cooldownService.getFailedAttempts(payload.email());
            if (failed >= 5) {
                cooldownService.addCooldown("block:" + payload.email(), 15 * 60);
            }
            throw new com.medvet.shared.exception.ValidationException("O token de ativação está expirado.");
        }

        Student student = repository.findByEmail(payload.email())
                .orElseThrow(() -> new com.medvet.shared.exception.EntityNotFoundException(
                    "Estudante associado ao token não encontrado."
                ));

        if (student.isActive()) {
            return true;
        }

        student.setActive(true);
        student.setUpdated_at(java.time.LocalDateTime.now());
        repository.saveAndFlush(student);
        cooldownService.resetFailedAttempts(payload.email());
        return true;
    }

    @Override
    public void sendRecoveryEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new com.medvet.shared.exception.ValidationException("O e-mail não pode ser nulo ou vazio.");
        }
        String cleanEmail = email.trim();

        Student student = repository.findByEmail(cleanEmail)
                .orElseThrow(() -> new EntityNotFoundException("Conta com o e-mail " + cleanEmail + " não foi encontrada."));

        if (cooldownService.isBlocked("recovery:" + cleanEmail)) {
            long remaining = cooldownService.getRemainingSeconds("recovery:" + cleanEmail);
            throw new com.medvet.shared.exception.ValidationException(
                "Por favor, aguarde " + remaining + " segundos para solicitar um novo e-mail de recuperação."
            );
        }

        long expiryEpoch = java.time.Instant.now().plus(10, java.time.temporal.ChronoUnit.MINUTES).getEpochSecond();
        com.medvet.shared.service.SecureTokenService.TokenPayload payload = 
            new com.medvet.shared.service.SecureTokenService.TokenPayload(
                cleanEmail,
                student.getName(),
                null,
                expiryEpoch
            );

        String token = secureTokenService.generateToken(payload);

        emailService.sendRecoveryEmail(cleanEmail, token);
        
        cooldownService.addCooldown("recovery:" + cleanEmail, 60);
    }

    @Override
    public void resetPassword(String token, String newPassword) {
        if (newPassword == null || newPassword.trim().length() < 8) {
            throw new com.medvet.shared.exception.ValidationException("A senha deve conter no mínimo 8 caracteres.");
        }

        com.medvet.shared.service.SecureTokenService.TokenPayload payload = secureTokenService.parseToken(token);
        if (payload == null || payload.isExpired()) {
            throw new com.medvet.shared.exception.ValidationException("O link de recuperação é inválido ou já expirou.");
        }

        Student student = repository.findByEmail(payload.email())
                .orElseThrow(() -> new EntityNotFoundException("Estudante associado ao token não encontrado."));

        PasswordEncoder encoder = passwordEncoderProvider.getIfAvailable();
        if (encoder == null) {
            encoder = new BCryptPasswordEncoder();
        }
        String encryptedPassword = encoder.encode(newPassword.trim());

        student.setPassword(encryptedPassword);
        student.setUpdated_at(java.time.LocalDateTime.now());
        repository.save(student);
    }

    @Override
    public void resendVerificationEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new com.medvet.shared.exception.ValidationException("O e-mail não pode ser nulo ou vazio.");
        }
        String cleanEmail = email.trim();

        Student student = repository.findByEmail(cleanEmail)
                .orElseThrow(() -> new com.medvet.shared.exception.EntityNotFoundException(
                    "Conta com o e-mail " + cleanEmail + " não foi encontrada."
                ));

        if (student.isActive()) {
            throw new com.medvet.shared.exception.ValidationException("Esta conta já está ativada.");
        }

        if (cooldownService.isBlocked("resend:" + cleanEmail)) {
            long remaining = cooldownService.getRemainingSeconds("resend:" + cleanEmail);
            throw new com.medvet.shared.exception.ValidationException(
                "Por favor, aguarde " + remaining + " segundos para solicitar um novo envio."
            );
        }

        long expiryEpoch = java.time.Instant.now().plus(15, java.time.temporal.ChronoUnit.MINUTES).getEpochSecond();
        com.medvet.shared.service.SecureTokenService.TokenPayload payload = 
            new com.medvet.shared.service.SecureTokenService.TokenPayload(
                cleanEmail,
                student.getName(),
                student.getPassword(),
                expiryEpoch
            );

        String token = secureTokenService.generateToken(payload);
        emailService.sendVerificationEmail(cleanEmail, token);

        cooldownService.addCooldown("resend:" + cleanEmail, 60);
    }
}
