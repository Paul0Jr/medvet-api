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

import com.medvet.modules.student.application.ISimulationService;
import com.medvet.modules.student.application.IStudentService;
import com.medvet.modules.student.application.IStudentSubjectService;
import com.medvet.modules.student.dto.response.SimulationResponseDTO;
import com.medvet.modules.student.dto.response.StudentResponseDTO;
import com.medvet.shared.config.CustomUserDetails;

class SimulationWebControllerTest {

    private MockMvc mockMvc;
    private ISimulationService simulationService;
    private IStudentService studentService;
    private IStudentSubjectService studentSubjectService;
    private CustomUserDetails userDetails;

    @BeforeEach
    void setUp() {
        simulationService = mock(ISimulationService.class);
        studentService = mock(IStudentService.class);
        studentSubjectService = mock(IStudentSubjectService.class);

        SimulationWebController controller = new SimulationWebController(
                simulationService,
                studentService,
                studentSubjectService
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
        SimulationResponseDTO response = new SimulationResponseDTO(Collections.emptyList(), "2029/2");
        when(simulationService.simulateSemesters(eq("joao@email.com"), any(), any())).thenReturn(response);

        // Act & Assert
        mockMvc.perform(post("/simulador/calcular")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"selectedSubjectIds\":[1,2,3],\"distributeOptatives\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estimatedCompletionSemester").value("2029/2"));

        verify(simulationService, times(1)).simulateSemesters(eq("joao@email.com"), any(), any());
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
}
