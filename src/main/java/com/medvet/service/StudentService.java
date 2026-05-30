package com.medvet.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.medvet.dto.StudentRequestDTO;
import com.medvet.dto.StudentResponseDTO;
import com.medvet.entity.Student;
import com.medvet.repository.StudentRepository;

@Service
@Transactional
public class StudentService {

    private final StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    public StudentResponseDTO create(StudentRequestDTO dto) {
        if (studentRepository.existsByEmail(dto.email())) {
            throw new IllegalArgumentException("Email já cadastrado: " + dto.email());
        }

        Student student = new Student(
            dto.name(),
            dto.email(),
            dto.password(),
            LocalDate.now(),
            LocalDateTime.now()
        );

        Student saved = studentRepository.save(student);
        return toResponseDTO(saved);
    }

    public StudentResponseDTO findById(Long id) {
        Student student = studentRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Aluno não encontrado: " + id));
        return toResponseDTO(student);
    }

    public StudentResponseDTO findByEmail(String email) {
        Student student = studentRepository.findByEmail(email)
            .orElseThrow(() -> new IllegalArgumentException("Aluno não encontrado: " + email));
        return toResponseDTO(student);
    }

    public List<StudentResponseDTO> findAll() {
        return studentRepository.findAll()
            .stream()
            .map(this::toResponseDTO)
            .collect(Collectors.toList());
    }

    public StudentResponseDTO update(Long id, StudentRequestDTO dto) {
        Student student = studentRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Aluno não encontrado: " + id));

        if (!student.getEmail().equals(dto.email()) && studentRepository.existsByEmail(dto.email())) {
            throw new IllegalArgumentException("Email já cadastrado: " + dto.email());
        }

        student.setName(dto.name());
        student.setPassword(dto.password());
        student.setUpdated_at(LocalDateTime.now());

        Student updated = studentRepository.save(student);
        return toResponseDTO(updated);
    }

    public void delete(Long id) {
        Student student = studentRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Aluno não encontrado: " + id));
        studentRepository.delete(student);
    }

    private StudentResponseDTO toResponseDTO(Student student) {
        return new StudentResponseDTO(
            student.getId(),
            student.getName(),
            student.getEmail(),
            student.getCreated_at()
        );
    }
}
