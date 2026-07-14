package com.medvet.modules.subject.api;

import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.medvet.modules.subject.application.IPrerequisiteService;
import com.medvet.modules.subject.application.ISubjectService;
import com.medvet.modules.subject.dto.request.SubjectRequestDTO;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;
import com.medvet.shared.service.ICacheVersionService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/subjects")
public class SubjectController {

    private final ISubjectService subjectService;
    private final IPrerequisiteService prerequisiteService;
    private final ICacheVersionService cacheVersionService;

    public SubjectController(
            ISubjectService subjectService,
            IPrerequisiteService prerequisiteService,
            ICacheVersionService cacheVersionService) {
        this.subjectService = subjectService;
        this.prerequisiteService = prerequisiteService;
        this.cacheVersionService = cacheVersionService;
    }

    @GetMapping
    public ResponseEntity<List<SubjectResponseDTO>> findAll(
            @RequestHeader(value = HttpHeaders.IF_NONE_MATCH, required = false) String ifNoneMatch) {
        
        java.time.LocalDateTime ultimaAtualizacao = cacheVersionService.getVersion("subject");
        
        String etag = "\"" + ultimaAtualizacao.toEpochSecond(java.time.ZoneOffset.UTC) + "\"";

        if (etag.equals(ifNoneMatch)) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED)
                    .header(HttpHeaders.CACHE_CONTROL, "no-cache, must-revalidate")
                    .build();
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-cache, must-revalidate")
                .eTag(etag)
                .body(subjectService.findAll());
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
