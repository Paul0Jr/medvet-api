package com.medvet;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsString;

import java.time.LocalDate;
import java.util.List;
import java.util.Collections;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import com.medvet.modules.student.application.IStudentService;
import com.medvet.modules.student.application.IStudentSubjectService;
import com.medvet.modules.student.domain.entity.EnrollmentStatus;
import com.medvet.modules.student.domain.entity.StudentSubject;
import com.medvet.modules.student.domain.entity.Student;
import com.medvet.modules.student.dto.response.StudentResponseDTO;
import com.medvet.modules.subject.domain.entity.Subject;
import com.medvet.modules.subject.infrastructure.repository.SubjectRepository;
import com.medvet.shared.config.CustomUserDetails;
import com.medvet.modules.student.application.IStudentPresentationService;
import org.springframework.ui.Model;
import org.springframework.security.core.userdetails.UserDetails;

class StudentWebControllerTest {

    private MockMvc mockMvc;
    private IStudentService studentService;
    private IStudentSubjectService studentSubjectService;
    private IStudentPresentationService studentPresentationService;
    private SubjectRepository subjectRepository;
    private CustomUserDetails userDetails;

    @BeforeEach
    void setUp() {
        studentService = mock(IStudentService.class);
        studentSubjectService = mock(IStudentSubjectService.class);
        studentPresentationService = mock(IStudentPresentationService.class);
        subjectRepository = mock(SubjectRepository.class);

        StudentWebController controller = new StudentWebController(
                studentService,
                studentSubjectService,
                studentPresentationService,
                subjectRepository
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
    void getPerfil_ShouldReturnPerfilViewWithPopulatedModel() throws Exception {
        // Arrange
        doAnswer(invocation -> {
            Model model = invocation.getArgument(1);
            model.addAttribute("student", new StudentResponseDTO(1L, "João Silva", "joao@email.com", LocalDate.now()));
            model.addAttribute("cursadas", Collections.emptyList());
            model.addAttribute("cursando", Collections.emptyList());
            model.addAttribute("totalRequiredCredits", 7);
            model.addAttribute("totalRequiredWorkload", 140);
            model.addAttribute("completedCredits", 4);
            model.addAttribute("completedWorkload", 80);
            model.addAttribute("inProgressCredits", 3);
            model.addAttribute("inProgressWorkload", 60);
            model.addAttribute("progressPercentage", (4.0 / 7.0) * 100);
            model.addAttribute("workloadPercentage", (80.0 / 140.0) * 100);
            return null;
        }).when(studentPresentationService).populateStudentProfileModel(any(UserDetails.class), any(Model.class));

        // Act & Assert
        mockMvc.perform(get("/perfil"))
                .andExpect(status().isOk())
                .andExpect(view().name("perfil"))
                .andExpect(model().attributeExists("student"))
                .andExpect(model().attributeExists("cursadas"))
                .andExpect(model().attributeExists("cursando"))
                .andExpect(model().attribute("totalRequiredCredits", 7))
                .andExpect(model().attribute("totalRequiredWorkload", 140))
                .andExpect(model().attribute("completedCredits", 4))
                .andExpect(model().attribute("completedWorkload", 80))
                .andExpect(model().attribute("inProgressCredits", 3))
                .andExpect(model().attribute("inProgressWorkload", 60))
                .andExpect(model().attribute("progressPercentage", (4.0 / 7.0) * 100))
                .andExpect(model().attribute("workloadPercentage", (80.0 / 140.0) * 100));

        verify(studentPresentationService, times(1)).populateStudentProfileModel(any(UserDetails.class), any(Model.class));
    }

    @Test
    void updateName_ShouldUpdateAndRedirect_WhenValid() throws Exception {
        // Arrange
        StudentResponseDTO studentDTO = new StudentResponseDTO(1L, "João Silva", "joao@email.com", LocalDate.now());
        when(studentService.findByEmail("joao@email.com")).thenReturn(studentDTO);

        // Act & Assert
        mockMvc.perform(post("/perfil/editar-nome")
                .param("name", "João Novo Nome"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/perfil"))
                .andExpect(flash().attribute("successMessage", "Nome de perfil atualizado com sucesso!"));

        verify(studentService, times(1)).updateName(1L, "João Novo Nome");

        // Verify Authentication was updated
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        CustomUserDetails principal = (CustomUserDetails) auth.getPrincipal();
        assertEquals("João Novo", principal.getFullName()); // first and second name of "João Novo Nome"
    }

    @Test
    void updateMatriz_ShouldRedirectWithError_WhenExceedsMaxCredits() throws Exception {
        // Arrange
        StudentResponseDTO studentDTO = new StudentResponseDTO(1L, "João Silva", "joao@email.com", LocalDate.now());
        when(studentService.findByEmail("joao@email.com")).thenReturn(studentDTO);

        // Mock subjects summing to > 36 credits
        Subject sub1 = new Subject(101, "Sub 1", 60, 1, false, 20, LocalDate.now(), null);
        sub1.setId(1L);
        Subject sub2 = new Subject(102, "Sub 2", 90, 2, false, 20, LocalDate.now(), null);
        sub2.setId(2L);
        when(subjectRepository.findAllById(any())).thenReturn(List.of(sub1, sub2));

        // Act & Assert
        mockMvc.perform(post("/perfil/matriz")
                .param("status-1", "CURSANDO")
                .param("status-2", "CURSANDO"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/perfil?editar=true"))
                .andExpect(flash().attribute("errorMessage", containsString("exceder o limite máximo de 36 créditos")));

        verify(studentSubjectService, never()).associateSubject(anyLong(), anyLong(), any());
    }

    @Test
    void updateMatriz_ShouldProcessAndRedirect_WhenValid() throws Exception {
        // Arrange
        StudentResponseDTO studentDTO = new StudentResponseDTO(1L, "João Silva", "joao@email.com", LocalDate.now());
        when(studentService.findByEmail("joao@email.com")).thenReturn(studentDTO);
        when(studentSubjectService.getProgress(eq(1L))).thenReturn(Collections.emptyList());

        // Act & Assert
        mockMvc.perform(post("/perfil/matriz")
                .param("status-1", "CONCLUIDA"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/perfil"));

        verify(studentSubjectService, times(1)).associateSubject(eq(1L), eq(1L), eq(EnrollmentStatus.CONCLUIDA));
    }
}
