package com.medvet.modules.professor.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.medvet.modules.professor.domain.interfaces.IProfessorService;
import com.medvet.modules.professor.dto.request.ProfessorRequestDTO;
import com.medvet.modules.professor.dto.response.ProfessorResponseDTO;
import com.medvet.modules.subject.domain.interfaces.ISubjectAssignmentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/professors")
public class ProfessorController {

    private final ISubjectAssignmentService subjectAssignmentService;
    private final IProfessorService professorService;

    public ProfessorController(IProfessorService professorService, ISubjectAssignmentService subjectAssignmentService) {
        this.professorService = professorService;
        this.subjectAssignmentService = subjectAssignmentService;
    }

    @GetMapping
    public List<ProfessorResponseDTO> findAll(@RequestParam(required = false) String name) {
        if (name != null && !name.isBlank()) {
            return professorService.findByName(name);
        }
        return professorService.findAllWithSubjects();
    }

    @GetMapping("/{id}")
    public ProfessorResponseDTO findById(@PathVariable Long id) {
        return professorService.findById(id);
    }

    @PostMapping
    public ResponseEntity<ProfessorResponseDTO> create(@Valid @RequestBody ProfessorRequestDTO dto) {
        ProfessorResponseDTO created = professorService.create(dto);
        return ResponseEntity
                .status(HttpStatus.CREATED) // 201
                .body(created);
    }

    @PutMapping("/{id}")
    public ProfessorResponseDTO update(
            @PathVariable Long id,
            @Valid @RequestBody ProfessorRequestDTO dto) {
        return professorService.update(id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        professorService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/subjects/{subjectId}")
    public ResponseEntity<Void> assignSubject(
            @PathVariable Long id,
            @PathVariable Long subjectId) {
        subjectAssignmentService.assignSubject(id, subjectId);
        return ResponseEntity.ok().build(); // 200
    }

    @DeleteMapping("/{id}/subjects/{subjectId}")
    public ResponseEntity<Void> unassignSubject(
            @PathVariable Long id,
            @PathVariable Long subjectId) {
        subjectAssignmentService.unassignSubject(id, subjectId);
        return ResponseEntity.ok().build(); // 200
    }
}