package com.medvet;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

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
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;
import com.medvet.shared.exception.DuplicateEntityException;

import jakarta.validation.Valid;

@Controller
public class GradeController {

    private final ISubjectService subjectService;
    private final IPrerequisiteService prerequisiteService;

    public GradeController(ISubjectService subjectService, IPrerequisiteService prerequisiteService) {
        this.subjectService = subjectService;
        this.prerequisiteService = prerequisiteService;
    }

    @GetMapping("/grade")
    public String getGrade(Model model) {
        populateGradeModel(model);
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
            populateGradeModel(model);
            model.addAttribute("editSubjectForm", new SubjectRequestDTO(null, "", null, null, null, null));
            return "grade";
        }
        
        try {
            subjectService.create(form);
            redirectAttributes.addFlashAttribute("successMessage", "Disciplina criada com sucesso!");
            return "redirect:/grade";
        } catch (DuplicateEntityException e) {
            model.addAttribute("errorMessage", e.getMessage());
            populateGradeModel(model);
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
            populateGradeModel(model);
            model.addAttribute("subjectForm", new SubjectRequestDTO(null, "", null, null, null, null));
            return "grade";
        }
        
        try {
            subjectService.update(id, form);
            redirectAttributes.addFlashAttribute("successMessage", "Disciplina atualizada com sucesso!");
            return "redirect:/grade";
        } catch (Exception e) {
            model.addAttribute("errorMessage", e.getMessage());
            populateGradeModel(model);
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

    private void populateGradeModel(Model model) {
        Map<Integer, List<SubjectResponseDTO>> semesters = new TreeMap<>();
        for (int i = 1; i <= 12; i++) {
            semesters.put(i, new ArrayList<>());
        }

        List<SubjectResponseDTO> subjects = subjectService.findAll();
        for (SubjectResponseDTO subject : subjects) {
            if (Boolean.TRUE.equals(subject.optative())) {
                semesters.get(12).add(subject);
            } else if (subject.semester() != null) {
                semesters.computeIfAbsent(subject.semester(), k -> new ArrayList<>()).add(subject);
            }
        }

        // Sort subjects by code within each semester
        for (List<SubjectResponseDTO> list : semesters.values()) {
            list.sort(java.util.Comparator.comparing(SubjectResponseDTO::code));
        }

        List<SubjectResponseDTO> allSubjects = new ArrayList<>(subjects);
        allSubjects.sort(java.util.Comparator.comparing(SubjectResponseDTO::name));
        model.addAttribute("subjects", allSubjects);

        model.addAttribute("semesters", semesters);
    }
}
