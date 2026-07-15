package com.medvet;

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
import com.medvet.modules.subject.application.IMatrizPresentationService;

import jakarta.validation.Valid;

@Controller
public class MatrizController {

    private final ISubjectService subjectService;
    private final IPrerequisiteService prerequisiteService;
    private final IMatrizPresentationService matrizPresentationService;

    public MatrizController(
            ISubjectService subjectService,
            IPrerequisiteService prerequisiteService,
            IMatrizPresentationService matrizPresentationService) {
        this.subjectService = subjectService;
        this.prerequisiteService = prerequisiteService;
        this.matrizPresentationService = matrizPresentationService;
    }

    @GetMapping("/matriz")
    public String getMatriz(Model model) {
        matrizPresentationService.populateMatrizModel(model);
        model.addAttribute("subjectForm", new SubjectRequestDTO(null, "", null, null, null, null));
        model.addAttribute("editSubjectForm", new SubjectRequestDTO(null, "", null, null, null, null));
        return "matriz";
    }

    @PostMapping("/matriz")
    public String createSubject(
            @ModelAttribute("subjectForm") @Valid SubjectRequestDTO form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        
        if (bindingResult.hasErrors()) {
            model.addAttribute("errorMessage", "Erro de validação nos dados fornecidos");
            matrizPresentationService.populateMatrizModel(model);
            model.addAttribute("editSubjectForm", new SubjectRequestDTO(null, "", null, null, null, null));
            return "matriz";
        }
        
        try {
            subjectService.create(form);
            redirectAttributes.addFlashAttribute("successMessage", "Disciplina criada com sucesso!");
            return "redirect:/matriz";
        } catch (DuplicateEntityException e) {
            model.addAttribute("errorMessage", e.getMessage());
            matrizPresentationService.populateMatrizModel(model);
            model.addAttribute("editSubjectForm", new SubjectRequestDTO(null, "", null, null, null, null));
            return "matriz";
        }
    }

    @PostMapping("/matriz/editar")
    public String updateSubject(
            @RequestParam("id") Long id,
            @ModelAttribute("editSubjectForm") @Valid SubjectRequestDTO form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        
        if (bindingResult.hasErrors()) {
            model.addAttribute("errorMessage", "Erro de validação nos dados fornecidos");
            matrizPresentationService.populateMatrizModel(model);
            model.addAttribute("subjectForm", new SubjectRequestDTO(null, "", null, null, null, null));
            return "matriz";
        }
        
        try {
            subjectService.update(id, form);
            redirectAttributes.addFlashAttribute("successMessage", "Disciplina atualizada com sucesso!");
            return "redirect:/matriz";
        } catch (Exception e) {
            model.addAttribute("errorMessage", e.getMessage());
            matrizPresentationService.populateMatrizModel(model);
            model.addAttribute("subjectForm", new SubjectRequestDTO(null, "", null, null, null, null));
            return "matriz";
        }
    }

    @PostMapping("/matriz/prerequisito/associar")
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
        return "redirect:/matriz";
    }

    @PostMapping("/matriz/prerequisito/desassociar")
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
        return "redirect:/matriz";
    }

    @GetMapping("/matriz/fluxograma")
    public String getFluxograma(Model model) {
        return "redirect:/matriz";
    }
}
