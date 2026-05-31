package com.medvet.modules.professor.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.medvet.modules.professor.dto.response.ProfessorResponseDTO;
import com.medvet.modules.professor.application.IProfessorService;
import com.medvet.modules.professor.dto.request.ProfessorRequestDTO;
import com.medvet.modules.subject.application.ISubjectAssignmentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/professors")
public class ProfessorController {

    private final IProfessorService professorService;
    private final ISubjectAssignmentService assignmentService;


    public ProfessorController(IProfessorService professorService, ISubjectAssignmentService assignmentService) {
        this.professorService = professorService;
        this.assignmentService = assignmentService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProfessorResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(professorService.findById(id));
    }

    @PostMapping
    public ResponseEntity<ProfessorResponseDTO> create(@RequestBody @Valid ProfessorRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(professorService.create(dto));
    }

    @GetMapping("/subject/{subjectId}")
    public ResponseEntity<List<ProfessorResponseDTO>> findBySubject(@PathVariable Long subjectId) {
        return ResponseEntity.ok(professorService.findBySubjectId(subjectId));
    }

    @PostMapping("/{professorId}/subjects/{subjectId}")
    public ResponseEntity<Void> assign(
            @PathVariable Long professorId,
            @PathVariable Long subjectId) {
        assignmentService.assignSubject(professorId, subjectId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{professorId}/subjects/{subjectId}")
    public ResponseEntity<Void> unassign(
            @PathVariable Long professorId,
            @PathVariable Long subjectId) {
        assignmentService.unassignSubject(professorId, subjectId);
        return ResponseEntity.noContent().build();
    }
}