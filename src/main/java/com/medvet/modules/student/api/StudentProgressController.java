package com.medvet.modules.student.api;

import com.medvet.modules.student.application.IStudentSubjectService;
import com.medvet.modules.student.domain.entity.Student;
import com.medvet.modules.student.domain.entity.StudentSubject;
import com.medvet.modules.student.dto.request.StudentProgressRequestDTO;
import com.medvet.modules.student.dto.response.StudentProgressResponseDTO;
import com.medvet.modules.student.infrastructure.repository.StudentRepository;
import com.medvet.shared.exception.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/students/me/subjects")
public class StudentProgressController {

    private final IStudentSubjectService studentSubjectService;
    private final StudentRepository studentRepository;

    public StudentProgressController(
            IStudentSubjectService studentSubjectService,
            StudentRepository studentRepository) {
        this.studentSubjectService = studentSubjectService;
        this.studentRepository = studentRepository;
    }

    private Student getAuthenticatedStudent(UserDetails userDetails) {
        if (userDetails == null) {
            throw new EntityNotFoundException("Usuário não autenticado.");
        }
        return studentRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new EntityNotFoundException("Aluno não encontrado para o e-mail: " + userDetails.getUsername()));
    }

    @PostMapping
    public ResponseEntity<StudentProgressResponseDTO> associateSubject(
            @RequestBody @Valid StudentProgressRequestDTO dto,
            @AuthenticationPrincipal UserDetails userDetails) {
        
        Student student = getAuthenticatedStudent(userDetails);
        StudentSubject studentSubject = studentSubjectService.associateSubject(student.getId(), dto.subjectId(), dto.status());
        
        StudentProgressResponseDTO response = new StudentProgressResponseDTO(
                studentSubject.getId(),
                studentSubject.getSubject().getId(),
                studentSubject.getSubject().getName(),
                studentSubject.getSubject().getCode(),
                studentSubject.getStatus()
        );
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{subjectId}")
    public ResponseEntity<Void> disassociateSubject(
            @PathVariable Long subjectId,
            @AuthenticationPrincipal UserDetails userDetails) {
        
        Student student = getAuthenticatedStudent(userDetails);
        studentSubjectService.disassociateSubject(student.getId(), subjectId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<StudentProgressResponseDTO>> getProgress(
            @AuthenticationPrincipal UserDetails userDetails) {
        
        Student student = getAuthenticatedStudent(userDetails);
        List<StudentSubject> progressList = studentSubjectService.getProgress(student.getId());
        
        List<StudentProgressResponseDTO> response = progressList.stream()
                .map(ss -> new StudentProgressResponseDTO(
                        ss.getId(),
                        ss.getSubject().getId(),
                        ss.getSubject().getName(),
                        ss.getSubject().getCode(),
                        ss.getStatus()
                ))
                .collect(Collectors.toList());
                
        return ResponseEntity.ok(response);
    }
}
