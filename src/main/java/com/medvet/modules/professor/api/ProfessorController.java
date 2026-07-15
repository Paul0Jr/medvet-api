package com.medvet.modules.professor.api;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.medvet.modules.professor.dto.response.ProfessorResponseDTO;
import com.medvet.modules.professor.application.IProfessorService;
import com.medvet.modules.professor.dto.request.ProfessorRequestDTO;
import com.medvet.modules.subject.application.ISubjectAssignmentService;
import com.medvet.shared.service.ICacheVersionService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/docentes")
public class ProfessorController {

    private final IProfessorService professorService;
    private final ISubjectAssignmentService assignmentService;
    private final ICacheVersionService cacheVersionService;


    public ProfessorController(
            IProfessorService professorService,
            ISubjectAssignmentService assignmentService,
            ICacheVersionService cacheVersionService) {
        this.professorService = professorService;
        this.assignmentService = assignmentService;
        this.cacheVersionService = cacheVersionService;
    }

    @GetMapping
    public ResponseEntity<List<ProfessorResponseDTO>> findAll(
            @RequestHeader(value = HttpHeaders.IF_NONE_MATCH, required = false) String ifNoneMatch) {
        
        java.time.LocalDateTime ultimaAtualizacao = cacheVersionService.getVersion("professor");
        
        String etag = "\"" + ultimaAtualizacao.toEpochSecond(java.time.ZoneOffset.UTC) + "\"";

        if (etag.equals(ifNoneMatch)) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED)
                    .header(HttpHeaders.CACHE_CONTROL, "no-cache, must-revalidate")
                    .build();
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-cache, must-revalidate")
                .eTag(etag)
                .body(professorService.findAllWithSubjects());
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