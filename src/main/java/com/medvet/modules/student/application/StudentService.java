package com.medvet.modules.student.application;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.medvet.modules.student.domain.entity.Student;
import com.medvet.modules.student.domain.interfaces.IStudentService;
import com.medvet.modules.student.dto.request.StudentRequestDTO;
import com.medvet.modules.student.dto.response.StudentResponseDTO;
import com.medvet.modules.student.infraestuture.mapper.StudentMapper;
import com.medvet.modules.student.infraestuture.repository.StudentRepository;
import com.medvet.shared.exception.DuplicateEntityException;
import com.medvet.shared.exception.EntityNotFoundException;

@Service
@Transactional
public class StudentService implements IStudentService {

    private final StudentRepository studentRepository;
    private final StudentMapper studentMapper;

    public StudentService(StudentRepository studentRepository, StudentMapper studentMapper) {
        this.studentRepository = studentRepository;
        this.studentMapper = studentMapper;
    }

    @Override
    public StudentResponseDTO create(StudentRequestDTO dto) {
        if (studentRepository.existsByEmail(dto.email())) {
            throw new DuplicateEntityException("Aluno com email " + dto.email() + " já cadastrado");
        }

        Student student = studentMapper.toStudent(dto);
        Student saved = studentRepository.save(student);
        return studentMapper.toResponseDTO(saved);
    }

    @Override
    public StudentResponseDTO findById(Long id) {
        Student student = studentRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Aluno com ID " + id + " não encontrado"));
        return studentMapper.toResponseDTO(student);
    }

    @Override
    public StudentResponseDTO findByEmail(String email) {
        Student student = studentRepository.findByEmail(email)
            .orElseThrow(() -> new EntityNotFoundException("Aluno com email " + email + " não encontrado"));
        return studentMapper.toResponseDTO(student);
    }

    @Override
    public List<StudentResponseDTO> findAll() {
        return studentRepository.findAll()
            .stream()
            .map(studentMapper::toResponseDTO)
            .collect(Collectors.toList());
    }

    @Override
    public StudentResponseDTO update(Long id, StudentRequestDTO dto) {
        Student student = studentRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Aluno com ID " + id + " não encontrado"));

        if (!student.getEmail().equals(dto.email()) && studentRepository.existsByEmail(dto.email())) {
            throw new DuplicateEntityException("Email " + dto.email() + " já cadastrado para outro aluno");
        }

        student.setName(dto.name());
        student.setPassword(dto.password());

        Student updated = studentRepository.save(student);
        return studentMapper.toResponseDTO(updated);
    }

    @Override
    public void delete(Long id) {
        Student student = studentRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Aluno com ID " + id + " não encontrado"));
        studentRepository.delete(student);
    }
}
