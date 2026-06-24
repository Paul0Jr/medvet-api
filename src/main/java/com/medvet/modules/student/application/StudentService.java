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
    private final com.medvet.modules.student.infrastructure.repository.VerificationTokenRepository verificationTokenRepository;
    private final com.medvet.shared.service.EmailService emailService;

    public StudentService(StudentRepository repository, IStudentMapper mapper, ObjectProvider<PasswordEncoder> passwordEncoderProvider,
                          com.medvet.modules.student.infrastructure.repository.VerificationTokenRepository verificationTokenRepository,
                          com.medvet.shared.service.EmailService emailService) {
        super(repository, "Student");
        this.mapper = mapper;
        this.passwordEncoderProvider = passwordEncoderProvider;
        this.verificationTokenRepository = verificationTokenRepository;
        this.emailService = emailService;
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
        // 1. Verifica se já existe um estudante REAL cadastrado e ativado com este e-mail
        if (repository.findByEmail(dto.email()).isPresent()) {
            throw new com.medvet.shared.exception.DuplicateEntityException("Já existe uma conta com este e-mail.");
        }

        PasswordEncoder encoder = passwordEncoderProvider.getIfAvailable();
        if (encoder == null) {
            encoder = new BCryptPasswordEncoder();
        }
        String encryptedPassword = encoder.encode(dto.password());

        // 2. Gera token único de 6 dígitos
        String code = String.format("%06d", new java.util.Random().nextInt(999999));
        
        // 3. Remove token antigo se já existir para este e-mail (permite re-cadastrar alterando dados antes da ativação)
        verificationTokenRepository.deleteByEmail(dto.email());

        // 4. Salva o novo token com as informações temporárias
        com.medvet.modules.student.domain.entity.VerificationToken verificationToken = new com.medvet.modules.student.domain.entity.VerificationToken(
            code,
            dto.email(),
            java.time.LocalDateTime.now().plusMinutes(15),
            dto.name(),
            encryptedPassword
        );
        verificationTokenRepository.save(verificationToken);

        // 5. Envia o e-mail
        emailService.sendVerificationEmail(dto.email(), code);

        // Retorna DTO temporário (estudante ainda não persistido com ID)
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
    public boolean activateAccount(String email, String code) {
        java.util.Optional<com.medvet.modules.student.domain.entity.VerificationToken> tokenOpt = 
                verificationTokenRepository.findByEmailAndToken(email, code);

        if (tokenOpt.isEmpty() || tokenOpt.get().isExpired()) {
            return false;
        }

        com.medvet.modules.student.domain.entity.VerificationToken token = tokenOpt.get();

        // 1. Cria o estudante de fato no banco de dados agora que foi validado
        Student student = new Student();
        student.setName(token.getName());
        student.setEmail(token.getEmail());
        student.setPassword(token.getPassword());
        student.setCreated_at(java.time.LocalDate.now());
        student.setUpdated_at(java.time.LocalDateTime.now());
        student.setActive(true);
        
        repository.save(student);

        // 2. Apaga o token utilizado
        verificationTokenRepository.delete(token);
        return true;
    }
}
