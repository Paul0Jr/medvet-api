package com.medvet.modules.subject.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.medvet.modules.subject.application.IPrerequisiteService;
import com.medvet.modules.subject.application.ISubjectService;
import com.medvet.modules.subject.dto.request.SubjectRequestDTO;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/subjects")
public class SubjectController {

    private final ISubjectService subjectService;
    private final IPrerequisiteService prerequisiteService;

    public SubjectController(ISubjectService subjectService, IPrerequisiteService prerequisiteService) {
        this.subjectService = subjectService;
        this.prerequisiteService = prerequisiteService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<SubjectResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(subjectService.findById(id));
    }

    @PostMapping
    public ResponseEntity<SubjectResponseDTO> create(@RequestBody @Valid SubjectRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(subjectService.create(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SubjectResponseDTO> update(
            @PathVariable Long id,
            @RequestBody @Valid SubjectRequestDTO dto) {
        return ResponseEntity.ok(subjectService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        subjectService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/prerequisites/{prereqId}")
    public ResponseEntity<Void> addPrerequisite(
            @PathVariable Long id,
            @PathVariable Long prereqId) {
        prerequisiteService.addPrerequisite(id, prereqId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}/prerequisites/{prereqId}")
    public ResponseEntity<Void> removePrerequisite(
            @PathVariable Long id,
            @PathVariable Long prereqId) {
        prerequisiteService.removePrerequisite(id, prereqId);
        return ResponseEntity.ok().build();
    }
}
