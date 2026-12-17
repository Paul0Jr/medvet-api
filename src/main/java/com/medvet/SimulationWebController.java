package com.medvet;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;

import com.medvet.modules.student.application.IAiSimulationService;
import com.medvet.modules.student.application.ISimulationService;
import com.medvet.modules.student.application.IStudentService;
import com.medvet.modules.student.dto.request.AiSimulationRequestDTO;
import com.medvet.modules.student.dto.request.SimulationRequestDTO;
import com.medvet.modules.student.dto.response.AiSimulationResponseDTO;
import com.medvet.modules.student.dto.response.StudentResponseDTO;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;
import com.medvet.shared.exception.ValidationException;
import com.medvet.shared.service.CooldownService;
import jakarta.validation.Valid;

@Controller
public class SimulationWebController {

    private static final int AI_SIMULATION_COOLDOWN_SECONDS = 15;

    private final ISimulationService simulationService;
    private final IAiSimulationService aiSimulationService;
    private final IStudentService studentService;
    private final com.medvet.modules.student.application.IStudentSubjectService studentSubjectService;
    private final CooldownService cooldownService;

    public SimulationWebController(
            ISimulationService simulationService,
            IAiSimulationService aiSimulationService,
            IStudentService studentService,
            com.medvet.modules.student.application.IStudentSubjectService studentSubjectService,
            CooldownService cooldownService) {
        this.simulationService = simulationService;
        this.aiSimulationService = aiSimulationService;
        this.studentService = studentService;
        this.studentSubjectService = studentSubjectService;
        this.cooldownService = cooldownService;
    }

    @GetMapping("/simulador")
    public String viewSimulador(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        if (userDetails == null) {
            return "redirect:/login";
        }

        StudentResponseDTO student = studentService.findByEmail(userDetails.getUsername());
        List<SubjectResponseDTO> eligibleSubjects = simulationService.getEligibleSubjects(userDetails.getUsername());
        
        List<com.medvet.modules.student.domain.entity.StudentSubject> progress = 
                studentSubjectService.getProgress(student.id());
        boolean hasCursando = progress.stream()
                .anyMatch(ss -> ss.getStatus() == com.medvet.modules.student.domain.entity.EnrollmentStatus.CURSANDO);

        model.addAttribute("student", student);
        model.addAttribute("eligibleSubjects", eligibleSubjects);
        model.addAttribute("hasCursando", hasCursando);

        return "simulador";
    }

    @PostMapping("/simulador/calcular")
    @ResponseBody
    public ResponseEntity<?> calcularProjecao(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody SimulationRequestDTO request) {
        
        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Usuário não autenticado.");
        }

        String cooldownKey = "ai-sim:" + userDetails.getUsername();
        if (cooldownService.isBlocked(cooldownKey)) {
            long remaining = cooldownService.getRemainingSeconds(cooldownKey);
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body("Aguarde " + remaining + " segundos antes de gerar uma nova simulação com IA.");
        }

        try {
            AiSimulationResponseDTO response = aiSimulationService.simulateWithAi(
                    userDetails.getUsername(),
                    new AiSimulationRequestDTO(
                            null,
                            request.distributeOptatives(),
                            request.selectedSubjectIds(),
                            null
                    )
            );
            cooldownService.addCooldown(cooldownKey, AI_SIMULATION_COOLDOWN_SECONDS);
            return ResponseEntity.ok(response);
        } catch (ValidationException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erro ao calcular a simulação: " + e.getMessage());
        }
    }

    @PostMapping("/simulador/simular-ia")
    @ResponseBody
    public ResponseEntity<?> simularComIa(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody(required = false) AiSimulationRequestDTO request) {

        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Usuário não autenticado.");
        }

        String cooldownKey = "ai-sim:" + userDetails.getUsername();
        if (cooldownService.isBlocked(cooldownKey)) {
            long remaining = cooldownService.getRemainingSeconds(cooldownKey);
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body("Aguarde " + remaining + " segundos antes de gerar uma nova simulação com IA.");
        }

        try {
            AiSimulationResponseDTO response = aiSimulationService.simulateWithAi(userDetails.getUsername(), request);
            cooldownService.addCooldown(cooldownKey, AI_SIMULATION_COOLDOWN_SECONDS);
            return ResponseEntity.ok(response);
        } catch (ValidationException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erro ao gerar a simulação com IA: " + e.getMessage());
        }
    }

    @PostMapping("/simulador/salvar")
    @ResponseBody
    public ResponseEntity<?> salvarMatricula(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody SimulationRequestDTO request) {
        
        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Usuário não autenticado.");
        }

        try {
            StudentResponseDTO student = studentService.findByEmail(userDetails.getUsername());

            // Validação: não pode possuir matérias com status CURSANDO
            List<com.medvet.modules.student.domain.entity.StudentSubject> progress = 
                    studentSubjectService.getProgress(student.id());
            boolean hasCursando = progress.stream()
                    .anyMatch(ss -> ss.getStatus() == com.medvet.modules.student.domain.entity.EnrollmentStatus.CURSANDO);
            if (hasCursando) {
                return ResponseEntity.badRequest().body("Você já possui disciplinas em andamento ('Cursando'). Por favor, conclua o semestre atual antes de efetivar uma nova matrícula.");
            }

            for (Long subjectId : request.selectedSubjectIds()) {
                studentSubjectService.associateSubject(
                        student.id(),
                        subjectId,
                        com.medvet.modules.student.domain.entity.EnrollmentStatus.CURSANDO
                );
            }
            return ResponseEntity.ok("Matrícula simulada salva com sucesso!");
        } catch (com.medvet.shared.exception.InvalidOperationException | ValidationException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erro ao salvar a matrícula: " + e.getMessage());
        }
    }
}
