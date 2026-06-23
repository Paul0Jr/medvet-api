package com.medvet;

import java.util.List;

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
import com.medvet.modules.professor.dto.response.ProfessorResponseDTO;
import com.medvet.modules.subject.application.ISubjectAssignmentService;
import com.medvet.modules.subject.application.ISubjectService;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;
import com.medvet.shared.exception.DuplicateEntityException;

import jakarta.validation.Valid;

@Controller
public class ProfessorWebController {

    private final IProfessorService professorService;
    private final ISubjectService subjectService;
    private final ISubjectAssignmentService assignmentService;

    public ProfessorWebController(
            IProfessorService professorService,
            ISubjectService subjectService,
            ISubjectAssignmentService assignmentService) {
        this.professorService = professorService;
        this.subjectService = subjectService;
        this.assignmentService = assignmentService;
    }

    @GetMapping("/professores")
    public String listProfessors(Model model) {
        List<ProfessorResponseDTO> professors = professorService.findAllWithSubjects();
        professors.sort(java.util.Comparator.comparing(p -> p.name().toLowerCase()));
        List<SubjectResponseDTO> subjects = subjectService.findAll();
        subjects.sort(java.util.Comparator.comparing(SubjectResponseDTO::name));
        
        model.addAttribute("professors", professors);
        model.addAttribute("subjects", subjects);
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
            List<ProfessorResponseDTO> professors = professorService.findAllWithSubjects();
            professors.sort(java.util.Comparator.comparing(p -> p.name().toLowerCase()));
            model.addAttribute("professors", professors);
            model.addAttribute("subjects", subjectService.findAll());
            model.addAttribute("editProfessorForm", new ProfessorRequestDTO(null, "", "", "", ""));
            return "professores";
        }
        
        try {
            professorService.create(form);
            redirectAttributes.addFlashAttribute("successMessage", "Professor criado com sucesso!");
            return "redirect:/professores";
        } catch (DuplicateEntityException e) {
            model.addAttribute("errorMessage", e.getMessage());
            List<ProfessorResponseDTO> professors = professorService.findAllWithSubjects();
            professors.sort(java.util.Comparator.comparing(p -> p.name().toLowerCase()));
            model.addAttribute("professors", professors);
            model.addAttribute("subjects", subjectService.findAll());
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
            List<ProfessorResponseDTO> professors = professorService.findAllWithSubjects();
            professors.sort(java.util.Comparator.comparing(p -> p.name().toLowerCase()));
            model.addAttribute("professors", professors);
            model.addAttribute("subjects", subjectService.findAll());
            model.addAttribute("professorForm", new ProfessorRequestDTO(null, "", "", "", ""));
            return "professores";
        }
        
        try {
            professorService.update(id, form);
            redirectAttributes.addFlashAttribute("successMessage", "Professor atualizado com sucesso!");
            return "redirect:/professores";
        } catch (Exception e) {
            model.addAttribute("errorMessage", e.getMessage());
            List<ProfessorResponseDTO> professors = professorService.findAllWithSubjects();
            professors.sort(java.util.Comparator.comparing(p -> p.name().toLowerCase()));
            model.addAttribute("professors", professors);
            model.addAttribute("subjects", subjectService.findAll());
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
