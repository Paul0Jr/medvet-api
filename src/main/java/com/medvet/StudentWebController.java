package com.medvet;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.medvet.shared.exception.InvalidOperationException;
import com.medvet.shared.exception.ValidationException;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.medvet.modules.student.application.IStudentService;
import com.medvet.modules.student.application.IStudentSubjectService;
import com.medvet.modules.student.domain.entity.EnrollmentStatus;
import com.medvet.modules.student.domain.entity.StudentSubject;
import com.medvet.modules.student.dto.response.StudentResponseDTO;
import com.medvet.shared.config.CustomUserDetails;
import com.medvet.modules.student.application.IStudentPresentationService;

@Controller
public class StudentWebController {

    private final IStudentService studentService;
    private final IStudentSubjectService studentSubjectService;
    private final IStudentPresentationService studentPresentationService;
    private final com.medvet.modules.subject.infrastructure.repository.SubjectRepository subjectRepository;

    public StudentWebController(
            IStudentService studentService,
            IStudentSubjectService studentSubjectService,
            IStudentPresentationService studentPresentationService,
            com.medvet.modules.subject.infrastructure.repository.SubjectRepository subjectRepository) {
        this.studentService = studentService;
        this.studentSubjectService = studentSubjectService;
        this.studentPresentationService = studentPresentationService;
        this.subjectRepository = subjectRepository;
    }

    @GetMapping("/perfil")
    public String getPerfil(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        if (userDetails == null) {
            return "redirect:/login";
        }
        studentPresentationService.populateStudentProfileModel(userDetails, model);
        return "perfil";
    }

    @PostMapping("/perfil/editar-nome")
    public String updateName(
            @RequestParam("name") String newName,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        
        if (userDetails == null) {
            return "redirect:/login";
        }

        try {
            StudentResponseDTO student = studentService.findByEmail(userDetails.getUsername());
            studentService.updateName(student.id(), newName);

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof CustomUserDetails) {
                CustomUserDetails oldDetails = (CustomUserDetails) auth.getPrincipal();
                CustomUserDetails newDetails = new CustomUserDetails(
                        oldDetails.getUsername(),
                        oldDetails.getPassword(),
                        oldDetails.isEnabled(),
                        oldDetails.isAccountNonExpired(),
                        oldDetails.isCredentialsNonExpired(),
                        oldDetails.isAccountNonLocked(),
                        oldDetails.getAuthorities(),
                        getFirstAndSecondName(newName)
                );
                Authentication newAuth = new UsernamePasswordAuthenticationToken(
                        newDetails, 
                        auth.getCredentials(), 
                        auth.getAuthorities()
                );
                SecurityContextHolder.getContext().setAuthentication(newAuth);
            }

            redirectAttributes.addFlashAttribute("successMessage", "Nome de perfil atualizado com sucesso!");
        } catch (com.medvet.shared.exception.ValidationException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Erro ao atualizar nome: " + e.getMessage());
        }

        return "redirect:/perfil";
    }

    @PostMapping("/perfil/matriz")
    public String updateMatriz(
            @RequestParam Map<String, String> allParams,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        if (userDetails == null) {
            return "redirect:/login";
        }

        StudentResponseDTO student;
        try {
            student = studentService.findByEmail(userDetails.getUsername());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessages", List.of("Erro ao buscar dados do estudante."));
            return "redirect:/perfil";
        }

        // Validação: limite máximo de 36 créditos para disciplinas CURSANDO
        List<Long> cursandoSubjectIds = new ArrayList<>();
        for (String key : allParams.keySet()) {
            if (key.startsWith("status-") && "CURSANDO".equals(allParams.get(key))) {
                try {
                    cursandoSubjectIds.add(Long.parseLong(key.substring(7)));
                } catch (NumberFormatException ignored) {}
            }
        }
        if (!cursandoSubjectIds.isEmpty()) {
            List<com.medvet.modules.subject.domain.entity.Subject> subjects = 
                    subjectRepository.findAllById(cursandoSubjectIds);
            int totalCursandoCredits = subjects.stream()
                    .mapToInt(com.medvet.modules.subject.domain.entity.Subject::getCredits)
                    .sum();
            if (totalCursandoCredits > 36) {
                redirectAttributes.addFlashAttribute("errorMessage", 
                        "A matrícula no semestre não pode exceder o limite máximo de 36 créditos permitidos pela UECE. Total selecionado: " + totalCursandoCredits + " créditos.");
                return "redirect:/perfil?editar=true";
            }
        }

        Long studentId = student.id();
        List<StudentSubject> progress = studentSubjectService.getProgress(studentId);
        Map<Long, EnrollmentStatus> currentAssociations = progress.stream()
                .collect(Collectors.toMap(ss -> ss.getSubject().getId(), StudentSubject::getStatus));

        List<String> errors = new ArrayList<>();
        int successCount = 0;

        for (String key : allParams.keySet()) {
            if (key.startsWith("status-")) {
                try {
                    Long subjectId = Long.parseLong(key.substring(7));
                    String newStatusStr = allParams.get(key);

                    EnrollmentStatus currentStatus = currentAssociations.get(subjectId);
                    String currentStatusStr = (currentStatus != null) ? currentStatus.name() : "NONE";

                    if (!currentStatusStr.equals(newStatusStr)) {
                        if ("NONE".equals(newStatusStr)) {
                            studentSubjectService.disassociateSubject(studentId, subjectId);
                        } else {
                            EnrollmentStatus statusEnum = EnrollmentStatus.valueOf(newStatusStr);
                            studentSubjectService.associateSubject(studentId, subjectId, statusEnum);
                        }
                        successCount++;
                    }
                } catch (InvalidOperationException | ValidationException e) {
                    errors.add(e.getMessage());
                } catch (Exception e) {
                    errors.add("Erro inesperado ao processar disciplina: " + e.getMessage());
                }
            }
        }

        if (successCount > 0) {
            redirectAttributes.addFlashAttribute("successMessage",
                    successCount + " alteração" + (successCount != 1 ? "ões" : "") + " salva" + (successCount != 1 ? "s" : "") + " com sucesso!");
        }

        if (!errors.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessages", errors);
            if (successCount == 0) {
                return "redirect:/perfil?editar=true";
            }
        }

        return "redirect:/perfil";
    }

    private String getFirstAndSecondName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            return "Estudante";
        }
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 0) {
            return "Estudante";
        }
        if (parts.length == 1) {
            return parts[0];
        }
        return parts[0] + " " + parts[1];
    }

    public static record ProfileStats(
            int progressPercentage,
            int totalCredits,
            int completedCredits,
            int totalWorkload,
            int completedWorkload,
            int totalSubjects,
            int completedCount,
            int enrolledCount
    ) {}
}
