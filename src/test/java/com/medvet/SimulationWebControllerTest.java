package com.medvet;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsString;

import java.util.Collections;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import com.medvet.modules.student.application.IAiSimulationService;
import com.medvet.modules.student.application.ISimulationService;
import com.medvet.modules.student.application.IStudentService;
import com.medvet.modules.student.application.IStudentSubjectService;
import com.medvet.modules.student.dto.response.AiSimulationResponseDTO;
import com.medvet.modules.student.dto.response.StudentResponseDTO;
import com.medvet.shared.config.CustomUserDetails;
import com.medvet.shared.service.CooldownService;

class SimulationWebControllerTest {

    private MockMvc mockMvc;
    private ISimulationService simulationService;
    private IAiSimulationService aiSimulationService;
    private IStudentService studentService;
    private IStudentSubjectService studentSubjectService;
    private CooldownService cooldownService;
    private CustomUserDetails userDetails;

    @BeforeEach
    void setUp() {
        simulationService = mock(ISimulationService.class);
        aiSimulationService = mock(IAiSimulationService.class);
        studentService = mock(IStudentService.class);
        studentSubjectService = mock(IStudentSubjectService.class);
        cooldownService = mock(CooldownService.class);

        SimulationWebController controller = new SimulationWebController(
                simulationService,
                aiSimulationService,
                studentService,
                studentSubjectService,
                cooldownService
        );

        InternalResourceViewResolver viewResolver = new InternalResourceViewResolver();
        viewResolver.setPrefix("/templates/");
        viewResolver.setSuffix(".html");

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setViewResolvers(viewResolver)
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();

        userDetails = new CustomUserDetails(
                "joao@email.com",
                "senha123",
                AuthorityUtils.createAuthorityList("ROLE_STUDENT"),
                "João Silva"
        );

        Authentication auth = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void viewSimulador_WithValidUser_ShouldReturnSimuladorView() throws Exception {
        // Arrange
        StudentResponseDTO student = new StudentResponseDTO(1L, "João", "joao@email.com", null);
        when(studentService.findByEmail("joao@email.com")).thenReturn(student);
        when(simulationService.getEligibleSubjects("joao@email.com")).thenReturn(Collections.emptyList());
        when(studentSubjectService.getProgress(eq(1L))).thenReturn(Collections.emptyList());

        // Act & Assert
        mockMvc.perform(get("/simulador"))
                .andExpect(status().isOk())
                .andExpect(view().name("simulador"))
                .andExpect(model().attributeExists("student"))
                .andExpect(model().attributeExists("eligibleSubjects"))
                .andExpect(model().attribute("hasCursando", false));
    }

    @Test
    void calcularProjecao_WithValidData_ShouldReturnResponseDTO() throws Exception {
        // Arrange
        AiSimulationResponseDTO response = new AiSimulationResponseDTO(
                Collections.emptyList(),
                "2029/2",
                "Plano gerado com IA",
                Collections.emptyMap(),
                Collections.emptyList(),
                false
        );
        when(cooldownService.isBlocked("ai-sim:joao@email.com")).thenReturn(false);
        when(aiSimulationService.simulateWithAi(eq("joao@email.com"), any())).thenReturn(response);

        // Act & Assert
        mockMvc.perform(post("/simulador/calcular")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"selectedSubjectIds\":[1,2,3],\"distributeOptatives\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estimatedCompletionSemester").value("2029/2"));

        verify(aiSimulationService, times(1)).simulateWithAi(eq("joao@email.com"), any());
        verify(simulationService, never()).simulateSemesters(any(), any(), any());
        verify(cooldownService, times(1)).addCooldown("ai-sim:joao@email.com", 15);
    }

    @Test
    void salvarMatricula_WithValidData_ShouldReturnOkStatus() throws Exception {
        // Arrange
        StudentResponseDTO student = new StudentResponseDTO(1L, "João", "joao@email.com", null);
        when(studentService.findByEmail("joao@email.com")).thenReturn(student);
        when(studentSubjectService.getProgress(eq(1L))).thenReturn(Collections.emptyList());

        // Act & Assert
        mockMvc.perform(post("/simulador/salvar")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"selectedSubjectIds\":[1,2]}"))
                .andExpect(status().isOk())
                .andExpect(content().string("Matrícula simulada salva com sucesso!"));

        verify(studentSubjectService, times(1)).associateSubject(eq(1L), eq(1L), any());
        verify(studentSubjectService, times(1)).associateSubject(eq(1L), eq(2L), any());
    }

    @Test
    void salvarMatricula_WhenAlreadyHasCursandoSubjects_ShouldReturnBadRequest() throws Exception {
        // Arrange
        StudentResponseDTO student = new StudentResponseDTO(1L, "João", "joao@email.com", null);
        when(studentService.findByEmail("joao@email.com")).thenReturn(student);
        
        // Simula uma matéria cursando
        com.medvet.modules.student.domain.entity.StudentSubject ss = new com.medvet.modules.student.domain.entity.StudentSubject(
                null, null, com.medvet.modules.student.domain.entity.EnrollmentStatus.CURSANDO
        );
        when(studentSubjectService.getProgress(eq(1L))).thenReturn(Collections.singletonList(ss));

        // Act & Assert
        mockMvc.perform(post("/simulador/salvar")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"selectedSubjectIds\":[1,2]}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("já possui disciplinas em andamento")));

        verify(studentSubjectService, never()).associateSubject(anyLong(), anyLong(), any());
    }

    @Test
    void simularComIa_WithValidRequest_ShouldReturnAiResponseAndAddCooldown() throws Exception {
        // Arrange
        AiSimulationResponseDTO response = new AiSimulationResponseDTO(
                Collections.emptyList(),
                "2029/2",
                "Estratégia equilibrada",
                Collections.emptyMap(),
                Collections.emptyList(),
                false
        );
        when(cooldownService.isBlocked("ai-sim:joao@email.com")).thenReturn(false);
        when(aiSimulationService.simulateWithAi(eq("joao@email.com"), any())).thenReturn(response);

        // Act & Assert
        mockMvc.perform(post("/simulador/simular-ia")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetCreditsPerSemester\":20,\"distributeOptatives\":true,\"preferencesText\":\"Foco em clínica\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estimatedCompletionSemester").value("2029/2"))
                .andExpect(jsonPath("$.overallStrategy").value("Estratégia equilibrada"))
                .andExpect(jsonPath("$.usedFallback").value(false));

        verify(aiSimulationService, times(1)).simulateWithAi(eq("joao@email.com"), any());
        verify(cooldownService, times(1)).addCooldown("ai-sim:joao@email.com", 15);
    }

    @Test
    void simularComIa_WhenCooldownActive_ShouldReturnTooManyRequests() throws Exception {
        // Arrange
        when(cooldownService.isBlocked("ai-sim:joao@email.com")).thenReturn(true);
        when(cooldownService.getRemainingSeconds("ai-sim:joao@email.com")).thenReturn(10L);

        // Act & Assert
        mockMvc.perform(post("/simulador/simular-ia")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetCreditsPerSemester\":20}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(content().string(containsString("Aguarde 10 segundos")));

        verify(aiSimulationService, never()).simulateWithAi(any(), any());
    }
}
