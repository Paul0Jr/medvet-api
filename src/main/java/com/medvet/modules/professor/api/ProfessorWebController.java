package com.medvet.modules.professor.api;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.medvet.modules.professor.application.IProfessorService;
import com.medvet.modules.professor.dto.request.ProfessorRequestDTO;
import com.medvet.modules.subject.application.ISubjectAssignmentService;
import com.medvet.shared.exception.DuplicateEntityException;
import com.medvet.shared.service.ICacheValidationService;
import com.medvet.modules.professor.application.IProfessorPresentationService;

import jakarta.validation.Valid;

@Controller
public class ProfessorWebController {

    private final IProfessorService professorService;
    private final ISubjectAssignmentService assignmentService;
    private final ICacheValidationService cacheValidationService;
    private final IProfessorPresentationService professorPresentationService;

    public ProfessorWebController(
            IProfessorService professorService,
            ISubjectAssignmentService assignmentService,
            ICacheValidationService cacheValidationService,
            IProfessorPresentationService professorPresentationService) {
        this.professorService = professorService;
        this.assignmentService = assignmentService;
        this.cacheValidationService = cacheValidationService;
        this.professorPresentationService = professorPresentationService;
    }

    @GetMapping("/professores")
    public String listProfessors(
            org.springframework.web.context.request.WebRequest webRequest,
            jakarta.servlet.http.HttpServletResponse response,
            Model model) {
        
        java.time.LocalDateTime lastModified = professorService.findMaxDataModificacao();
        if (lastModified == null) {
            lastModified = java.time.LocalDateTime.of(1970, 1, 1, 0, 0);
        }

        if (cacheValidationService.checkNotModified(webRequest, response, lastModified)) {
            return null;
        }

        professorPresentationService.populateProfessorModel(model);
        model.addAttribute("professorForm", new ProfessorRequestDTO(null, "", "", "", ""));
        model.addAttribute("editProfessorForm", new ProfessorRequestDTO(null, "", "", "", ""));
        return "professores";
    }

    @PostMapping("/professores")
    public String createProfessor(
            @ModelAttribute("professorForm") @Valid ProfessorRequestDTO form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        
        if (bindingResult.hasErrors()) {
            model.addAttribute("errorMessage", "Erro de validação nos dados fornecidos");
            professorPresentationService.populateProfessorModel(model);
            model.addAttribute("editProfessorForm", new ProfessorRequestDTO(null, "", "", "", ""));
            return "professores";
        }
        
        try {
            professorService.create(form);
            redirectAttributes.addFlashAttribute("successMessage", "Professor criado com sucesso!");
            return "redirect:/professores";
        } catch (DuplicateEntityException e) {
            model.addAttribute("errorMessage", e.getMessage());
            professorPresentationService.populateProfessorModel(model);
            model.addAttribute("editProfessorForm", new ProfessorRequestDTO(null, "", "", "", ""));
            return "professores";
        }
    }

    @PostMapping("/professores/editar")
    public String updateProfessor(
            @RequestParam("id") Long id,
            @ModelAttribute("editProfessorForm") @Valid ProfessorRequestDTO form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        
        if (bindingResult.hasErrors()) {
            model.addAttribute("errorMessage", "Erro de validação nos dados fornecidos");
            professorPresentationService.populateProfessorModel(model);
            model.addAttribute("professorForm", new ProfessorRequestDTO(null, "", "", "", ""));
            return "professores";
        }
        
        try {
            professorService.update(id, form);
            redirectAttributes.addFlashAttribute("successMessage", "Professor atualizado com sucesso!");
            return "redirect:/professores";
        } catch (Exception e) {
            model.addAttribute("errorMessage", e.getMessage());
            professorPresentationService.populateProfessorModel(model);
            model.addAttribute("professorForm", new ProfessorRequestDTO(null, "", "", "", ""));
            return "professores";
        }
    }

    @PostMapping("/professores/associar")
    public String assignSubject(
            @RequestParam("professorId") Long professorId,
            @RequestParam("subjectId") Long subjectId,
            RedirectAttributes redirectAttributes) {
        try {
            assignmentService.assignSubject(professorId, subjectId);
            redirectAttributes.addFlashAttribute("successMessage", "Disciplina associada com sucesso!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Erro ao associar disciplina: " + e.getMessage());
        }
        return "redirect:/professores";
    }

    @PostMapping("/professores/desassociar")
    public String unassignSubject(
            @RequestParam("professorId") Long professorId,
            @RequestParam("subjectId") Long subjectId,
            RedirectAttributes redirectAttributes) {
        try {
            assignmentService.unassignSubject(professorId, subjectId);
            redirectAttributes.addFlashAttribute("successMessage", "Disciplina desassociada com sucesso!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Erro ao desassociar disciplina: " + e.getMessage());
        }
        return "redirect:/professores";
    }
}
