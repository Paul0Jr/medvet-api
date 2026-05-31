package com.medvet.modules.student.infrastructure.mapper;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.stereotype.Component;

import com.medvet.modules.student.domain.entity.Student;
import com.medvet.modules.student.dto.request.StudentRequestDTO;
import com.medvet.modules.student.dto.response.StudentResponseDTO;

@Component
public class StudentMapper implements IStudentMapper {

    @Override
    public StudentResponseDTO toResponseDTO(Student student) {
        return new StudentResponseDTO(
                student.getId(),
                student.getName(),
                student.getEmail(),
                student.getCreated_at());
    }

    @Override
    public Student toEntity(StudentRequestDTO dto) {
        return new Student(
                dto.name(),
                dto.email(),
                dto.password(),
                LocalDate.now(), LocalDateTime.now());
    }

    @Override
    public void updateEntity(StudentRequestDTO dto, Student student) {
        if (dto.name() != null)
            student.setName(dto.name());
        if (dto.email() != null)
            student.setEmail(dto.email());

        student.setUpdated_at(LocalDateTime.now());
    }
}