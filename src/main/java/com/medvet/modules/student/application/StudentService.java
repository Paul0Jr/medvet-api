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
        if (repository.findByEmail(dto.email()).isPresent()) {
            throw new com.medvet.shared.exception.DuplicateEntityException("Já existe uma conta com este e-mail.");
        }

        // Verifica limite de requisições / Cooldown
        if (cooldownService.isBlocked(dto.email())) {
            long remaining = cooldownService.getRemainingSeconds(dto.email());
            throw new com.medvet.shared.exception.ValidationException(
                "Por favor, aguarde " + remaining + " segundos para solicitar um novo link de confirmação."
            );
        }

        PasswordEncoder encoder = passwordEncoderProvider.getIfAvailable();
        if (encoder == null) {
            encoder = new BCryptPasswordEncoder();
        }
        String encryptedPassword = encoder.encode(dto.password());

        // Cria o payload do token JWT
        long expiryEpoch = java.time.LocalDateTime.now().plusMinutes(15).toEpochSecond(java.time.ZoneOffset.UTC);
        com.medvet.shared.service.SecureTokenService.TokenPayload payload = 
            new com.medvet.shared.service.SecureTokenService.TokenPayload(
                dto.email(),
                dto.name(),
                encryptedPassword,
                expiryEpoch
            );

        String token = secureTokenService.generateToken(payload);

        // Dispara o e-mail com o link contendo o token
        emailService.sendVerificationEmail(dto.email(), token);

        // Adiciona cooldown de 60 segundos
        cooldownService.addCooldown(dto.email(), 60);

        return new StudentResponseDTO(null, dto.name(), dto.email(), java.time.LocalDate.now());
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
    public boolean activateAccount(String token) {
        com.medvet.shared.service.SecureTokenService.TokenPayload payload = secureTokenService.parseToken(token);

        if (payload == null || payload.isExpired()) {
            return false;
        }

        // Verifica se já existe um estudante com este e-mail
        if (repository.findByEmail(payload.email()).isPresent()) {
            return true; // Já foi ativado anteriormente
        }

        Student student = new Student();
        student.setName(payload.name());
        student.setEmail(payload.email());
        student.setPassword(payload.password());
        student.setCreated_at(java.time.LocalDate.now());
        student.setUpdated_at(java.time.LocalDateTime.now());
        student.setActive(true);
        
        repository.save(student);
        return true;
    }
}
