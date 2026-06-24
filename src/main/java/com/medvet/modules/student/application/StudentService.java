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

    public StudentService(StudentRepository repository, IStudentMapper mapper, ObjectProvider<PasswordEncoder> passwordEncoderProvider) {
        super(repository, "Student");
        this.mapper = mapper;
        this.passwordEncoderProvider = passwordEncoderProvider;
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
        Student student = mapper.toEntity(dto);
        PasswordEncoder encoder = passwordEncoderProvider.getIfAvailable();
        if (encoder == null) {
            encoder = new BCryptPasswordEncoder();
        }
        student.setPassword(encoder.encode(student.getPassword()));
        return toResponseDTO(repository.save(student));
    }

    @Override
    public StudentResponseDTO update(Long id, StudentRequestDTO dto) {
        Student student = findEntityById(id);
        mapper.updateEntity(dto, student);
        return toResponseDTO(repository.save(student));
    }

}
