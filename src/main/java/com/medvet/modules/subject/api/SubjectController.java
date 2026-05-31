package com.medvet.modules.subject.api;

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

import com.medvet.modules.subject.domain.interfaces.IPrerequisiteService;
import com.medvet.modules.subject.domain.interfaces.ISubjectService;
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

    @GetMapping
    public List<SubjectResponseDTO> findAll(
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Long professorId) {
        if (semester != null) {
            return subjectService.findBySemester(semester);
        }
        if (name != null && !name.isBlank()) {
            return subjectService.findByName(name);
        }
        if (professorId != null) {
            return subjectService.findByProfessorId(professorId);
        }
        return subjectService.findAllRequired();
    }

    @GetMapping("/{id}")
    public SubjectResponseDTO findById(@PathVariable Long id) {
        return subjectService.findById(id);
    }

    @GetMapping("/code/{code}")
    public SubjectResponseDTO findByCode(@PathVariable Integer code) {
        return subjectService.findByCode(code);
    }

    @PostMapping
    public ResponseEntity<SubjectResponseDTO> create(
            @Valid @RequestBody SubjectRequestDTO dto) {
        SubjectResponseDTO created = subjectService.create(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public SubjectResponseDTO update(
            @PathVariable Long id,
            @Valid @RequestBody SubjectRequestDTO dto) {
        return subjectService.update(id, dto);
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
