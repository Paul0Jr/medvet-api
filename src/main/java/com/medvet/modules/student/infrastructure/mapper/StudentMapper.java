package com.medvet.modules.student.infrastructure.mapper;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.stereotype.Component;

import com.medvet.modules.student.domain.entity.Student;
import com.medvet.modules.student.dto.request.StudentRequestDTO;
import com.medvet.modules.student.dto.response.StudentResponseDTO;

@Component
public class StudentMapper {

    public StudentResponseDTO toResponseDTO(Student student) {
        return new StudentResponseDTO(
            student.getId(),
            student.getName(),
            student.getEmail(),
            student.getCreated_at()
        );
    }

    public Student toStudent(StudentRequestDTO dto) {
        return new Student(
            dto.name(),
            dto.email(),
            dto.password(),
            LocalDate.now(),
            LocalDateTime.now()
        );
    }
}
