package com.medvet.modules.subject.api;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.medvet.modules.subject.application.IPrerequisiteService;
import com.medvet.modules.subject.application.ISubjectService;
import com.medvet.modules.subject.dto.request.SubjectRequestDTO;
import com.medvet.shared.exception.DuplicateEntityException;
import com.medvet.shared.service.ICacheValidationService;
import com.medvet.modules.subject.application.IGradePresentationService;

import jakarta.validation.Valid;

@Controller
public class GradeController {

    private final ISubjectService subjectService;
    private final IPrerequisiteService prerequisiteService;
    private final ICacheValidationService cacheValidationService;
    private final IGradePresentationService gradePresentationService;

    public GradeController(
            ISubjectService subjectService,
            IPrerequisiteService prerequisiteService,
            ICacheValidationService cacheValidationService,
            IGradePresentationService gradePresentationService) {
        this.subjectService = subjectService;
        this.prerequisiteService = prerequisiteService;
        this.cacheValidationService = cacheValidationService;
        this.gradePresentationService = gradePresentationService;
    }

    @GetMapping("/grade")
    public String getGrade(
            org.springframework.web.context.request.WebRequest webRequest,
            jakarta.servlet.http.HttpServletResponse response,
            Model model) {
        
        java.time.LocalDateTime lastModified = subjectService.findMaxDataModificacao();
        if (lastModified == null) {
            lastModified = java.time.LocalDateTime.of(1970, 1, 1, 0, 0);
        }

        if (cacheValidationService.checkNotModified(webRequest, response, lastModified)) {
            return null;
        }

        gradePresentationService.populateGradeModel(model);
        model.addAttribute("subjectForm", new SubjectRequestDTO(null, "", null, null, null, null));
        model.addAttribute("editSubjectForm", new SubjectRequestDTO(null, "", null, null, null, null));
        return "grade";
    }

    @PostMapping("/grade")
    public String createSubject(
            @ModelAttribute("subjectForm") @Valid SubjectRequestDTO form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        
        if (bindingResult.hasErrors()) {
            model.addAttribute("errorMessage", "Erro de validação nos dados fornecidos");
            gradePresentationService.populateGradeModel(model);
            model.addAttribute("editSubjectForm", new SubjectRequestDTO(null, "", null, null, null, null));
            return "grade";
        }
        
        try {
            subjectService.create(form);
            redirectAttributes.addFlashAttribute("successMessage", "Disciplina criada com sucesso!");
            return "redirect:/grade";
        } catch (DuplicateEntityException e) {
            model.addAttribute("errorMessage", e.getMessage());
            gradePresentationService.populateGradeModel(model);
            model.addAttribute("editSubjectForm", new SubjectRequestDTO(null, "", null, null, null, null));
            return "grade";
        }
    }

    @PostMapping("/grade/editar")
    public String updateSubject(
            @RequestParam("id") Long id,
            @ModelAttribute("editSubjectForm") @Valid SubjectRequestDTO form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        
        if (bindingResult.hasErrors()) {
            model.addAttribute("errorMessage", "Erro de validação nos dados fornecidos");
            gradePresentationService.populateGradeModel(model);
            model.addAttribute("subjectForm", new SubjectRequestDTO(null, "", null, null, null, null));
            return "grade";
        }
        
        try {
            subjectService.update(id, form);
            redirectAttributes.addFlashAttribute("successMessage", "Disciplina atualizada com sucesso!");
            return "redirect:/grade";
        } catch (Exception e) {
            model.addAttribute("errorMessage", e.getMessage());
            gradePresentationService.populateGradeModel(model);
            model.addAttribute("subjectForm", new SubjectRequestDTO(null, "", null, null, null, null));
            return "grade";
        }
    }

    @PostMapping("/grade/prerequisito/associar")
    public String associarPrerequisito(
            @RequestParam("subjectId") Long subjectId,
            @RequestParam("prerequisiteId") Long prerequisiteId,
            RedirectAttributes redirectAttributes) {
        try {
            prerequisiteService.addPrerequisite(subjectId, prerequisiteId);
            redirectAttributes.addFlashAttribute("successMessage", "Pré-requisito associado com sucesso!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/grade";
    }

    @PostMapping("/grade/prerequisito/desassociar")
    public String desassociarPrerequisito(
            @RequestParam("subjectId") Long subjectId,
            @RequestParam("prerequisiteId") Long prerequisiteId,
            RedirectAttributes redirectAttributes) {
        try {
            prerequisiteService.removePrerequisite(subjectId, prerequisiteId);
            redirectAttributes.addFlashAttribute("successMessage", "Pré-requisito desassociado com sucesso!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/grade";
    }

    @GetMapping("/grade/fluxograma")
    public String getFluxograma(Model model) {
        return "redirect:/grade";
    }
}
