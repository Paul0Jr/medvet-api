package com.medvet.modules.student.application;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import com.medvet.modules.subject.dto.response.SubjectMinimalDTO;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;

import com.medvet.StudentWebController;
import com.medvet.modules.student.domain.entity.EnrollmentStatus;
import com.medvet.modules.student.domain.entity.StudentSubject;
import com.medvet.modules.student.dto.response.StudentResponseDTO;
import com.medvet.modules.subject.application.ISubjectService;
import com.medvet.modules.subject.domain.entity.Subject;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;

@Service
public class StudentPresentationService implements IStudentPresentationService {

    private final IStudentService studentService;
    private final IStudentSubjectService studentSubjectService;
    private final ISubjectService subjectService;

    public StudentPresentationService(
            IStudentService studentService,
            IStudentSubjectService studentSubjectService,
            ISubjectService subjectService) {
        this.studentService = studentService;
        this.studentSubjectService = studentSubjectService;
        this.subjectService = subjectService;
    }

    @Override
    public void populateStudentProfileModel(UserDetails userDetails, Model model) {
        StudentResponseDTO student = studentService.findByEmail(userDetails.getUsername());
        Long studentId = student.id();

        List<StudentSubject> progress = studentSubjectService.getProgress(studentId);
        List<SubjectResponseDTO> allSubjects = subjectService.findAll();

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

        model.addAttribute("student", student);
        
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

        StudentWebController.ProfileStats stats = new StudentWebController.ProfileStats(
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

        Set<Long> completedIds = progress.stream()
                .filter(ss -> ss.getStatus() == EnrollmentStatus.CONCLUIDA)
                .map(ss -> ss.getSubject().getId())
                .collect(Collectors.toSet());

        Set<Long> progressIds = progress.stream()
                .filter(ss -> ss.getStatus() == EnrollmentStatus.CONCLUIDA || ss.getStatus() == EnrollmentStatus.CURSANDO)
                .map(ss -> ss.getSubject().getId())
                .collect(Collectors.toSet());

        Map<Integer, List<SubjectResponseDTO>> semesters = new HashMap<>();
        for (int i = 1; i <= 12; i++) {
            semesters.put(i, new ArrayList<>());
        }

        for (SubjectResponseDTO subject : allSubjects) {
            boolean hasProgress = progressIds.contains(subject.id());
            boolean prereqsMet = true;
            if (!hasProgress && subject.prerequisites() != null) {
                for (SubjectMinimalDTO prereq : subject.prerequisites()) {
                    if (!completedIds.contains(prereq.id())) {
                        prereqsMet = false;
                        break;
                    }
                }
            }

            if (hasProgress || prereqsMet) {
                if (Boolean.TRUE.equals(subject.optative())) {
                    semesters.get(12).add(subject);
                } else {
                    Integer sem = subject.semester();
                    if (sem != null && sem >= 1 && sem <= 11) {
                        semesters.get(sem).add(subject);
                    }
                }
            }
        }

        for (int i = 1; i <= 12; i++) {
            semesters.get(i).sort(Comparator.comparing(SubjectResponseDTO::code));
        }
        model.addAttribute("semesters", semesters);

        Map<Long, String> progressMap = new HashMap<>();
        for (StudentSubject ss : progress) {
            if (ss.getSubject() != null && ss.getStatus() != null) {
                progressMap.put(ss.getSubject().getId(), ss.getStatus().name());
            }
        }
        model.addAttribute("progressMap", progressMap);
    }
}
