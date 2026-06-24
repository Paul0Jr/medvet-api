package com.medvet;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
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
import com.medvet.modules.subject.application.ISubjectService;
import com.medvet.modules.subject.domain.entity.Subject;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;
import com.medvet.shared.config.CustomUserDetails;

@Controller
public class StudentWebController {

    private final IStudentService studentService;
    private final IStudentSubjectService studentSubjectService;
    private final ISubjectService subjectService;

    public StudentWebController(
            IStudentService studentService,
            IStudentSubjectService studentSubjectService,
            ISubjectService subjectService) {
        this.studentService = studentService;
        this.studentSubjectService = studentSubjectService;
        this.subjectService = subjectService;
    }

    @GetMapping("/perfil")
    public String getPerfil(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        if (userDetails == null) {
            return "redirect:/login";
        }

        // Buscar o estudante autenticado pelo e-mail
        StudentResponseDTO student = studentService.findByEmail(userDetails.getUsername());
        Long studentId = student.id();

        // Obter progresso e a lista de disciplinas
        List<StudentSubject> progress = studentSubjectService.getProgress(studentId);
        List<SubjectResponseDTO> allSubjects = subjectService.findAll();

        // Estatísticas com base nas disciplinas curriculares (optative == false)
        int totalRequiredCredits = 0;
        int totalRequiredWorkload = 0;
        int totalRequiredSubjects = 0;

        for (SubjectResponseDTO subject : allSubjects) {
            if (Boolean.FALSE.equals(subject.optative())) {
                totalRequiredCredits += subject.credits();
                totalRequiredWorkload += subject.workload();
                totalRequiredSubjects++;
            }
        }

        int completedCredits = 0;
        int completedWorkload = 0;
        int inProgressCredits = 0;
        int inProgressWorkload = 0;

        for (StudentSubject ss : progress) {
            Subject subject = ss.getSubject();
            if (Boolean.FALSE.equals(subject.getOptative())) {
                if (ss.getStatus() == EnrollmentStatus.CONCLUIDA) {
                    completedCredits += subject.getCredits();
                    completedWorkload += subject.getWorkload();
                } else if (ss.getStatus() == EnrollmentStatus.CURSANDO) {
                    inProgressCredits += subject.getCredits();
                    inProgressWorkload += subject.getWorkload();
                }
            }
        }

        double progressPercentage = totalRequiredCredits > 0 
                ? ((double) completedCredits / totalRequiredCredits) * 100 
                : 0.0;

        double workloadPercentage = totalRequiredWorkload > 0 
                ? ((double) completedWorkload / totalRequiredWorkload) * 100 
                : 0.0;

        // Listas estruturadas e ordenadas por nome da disciplina
        List<StudentSubject> cursadas = progress.stream()
                .filter(ss -> ss.getStatus() == EnrollmentStatus.CONCLUIDA)
                .sorted(Comparator
                    .comparing((StudentSubject ss) -> ss.getSubject().getSemester() == null ? Integer.MAX_VALUE : ss.getSubject().getSemester())
                    .thenComparing(ss -> ss.getSubject().getName().toLowerCase()))
                .collect(Collectors.toList());

        List<StudentSubject> cursando = progress.stream()
                .filter(ss -> ss.getStatus() == EnrollmentStatus.CURSANDO)
                .sorted(Comparator
                    .comparing((StudentSubject ss) -> ss.getSubject().getSemester() == null ? Integer.MAX_VALUE : ss.getSubject().getSemester())
                    .thenComparing(ss -> ss.getSubject().getName().toLowerCase()))
                .collect(Collectors.toList());

        // Adicionar tudo ao model (usando nomes em inglês e português para compatibilidade)
        model.addAttribute("student", student);
        
        // Listas de disciplinas
        model.addAttribute("cursadas", cursadas);
        model.addAttribute("concluidas", cursadas);
        model.addAttribute("completedSubjects", cursadas);
        model.addAttribute("cursando", cursando);
        model.addAttribute("inProgressSubjects", cursando);
        model.addAttribute("enrolledSubjects", cursando);

        // Estatísticas
        model.addAttribute("totalRequiredCredits", totalRequiredCredits);
        model.addAttribute("totalCreditosObrigatorios", totalRequiredCredits);
        
        model.addAttribute("totalRequiredWorkload", totalRequiredWorkload);
        model.addAttribute("totalCargaHorariaObrigatoria", totalRequiredWorkload);

        model.addAttribute("completedCredits", completedCredits);
        model.addAttribute("creditosConcluidos", completedCredits);

        model.addAttribute("completedWorkload", completedWorkload);
        model.addAttribute("cargaHorariaConcluida", completedWorkload);

        model.addAttribute("inProgressCredits", inProgressCredits);
        model.addAttribute("creditosEmAndamento", inProgressCredits);

        model.addAttribute("inProgressWorkload", inProgressWorkload);
        model.addAttribute("cargaHorariaEmAndamento", inProgressWorkload);

        model.addAttribute("progressPercentage", progressPercentage);
        model.addAttribute("percentualProgresso", progressPercentage);

        model.addAttribute("workloadPercentage", workloadPercentage);
        model.addAttribute("percentualProgressoCargaHoraria", workloadPercentage);

        int completedMandatoryCount = (int) cursadas.stream()
                .filter(ss -> ss.getSubject() != null && Boolean.FALSE.equals(ss.getSubject().getOptative()))
                .count();

        int enrolledMandatoryCount = (int) cursando.stream()
                .filter(ss -> ss.getSubject() != null && Boolean.FALSE.equals(ss.getSubject().getOptative()))
                .count();

        // Criar o objeto stats esperado por perfil.html
        ProfileStats stats = new ProfileStats(
                (int) Math.round(progressPercentage),
                totalRequiredCredits,
                completedCredits,
                totalRequiredWorkload,
                completedWorkload,
                totalRequiredSubjects,
                completedMandatoryCount,
                enrolledMandatoryCount
        );
        model.addAttribute("stats", stats);

        // Build semesters map (semestre 1 a 11 para obrigatórias, e semestre 12 para as optativas)
        Map<Integer, List<SubjectResponseDTO>> semesters = new HashMap<>();
        for (int i = 1; i <= 12; i++) {
            semesters.put(i, new ArrayList<>());
        }

        for (SubjectResponseDTO subject : allSubjects) {
            if (Boolean.TRUE.equals(subject.optative())) {
                semesters.get(12).add(subject);
            } else {
                Integer sem = subject.semester();
                if (sem != null && sem >= 1 && sem <= 11) {
                    semesters.get(sem).add(subject);
                }
            }
        }

        // Sort subjects by code within each semester
        for (int i = 1; i <= 12; i++) {
            semesters.get(i).sort(Comparator.comparing(SubjectResponseDTO::code));
        }
        model.addAttribute("semesters", semesters);

        // Build progressMap
        Map<Long, String> progressMap = new HashMap<>();
        for (StudentSubject ss : progress) {
            if (ss.getSubject() != null && ss.getStatus() != null) {
                progressMap.put(ss.getSubject().getId(), ss.getStatus().name());
            }
        }
        model.addAttribute("progressMap", progressMap);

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

            // Atualizar o objeto Authentication no SecurityContextHolder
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

    @PostMapping("/perfil/grade")
    public String updateGrade(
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
