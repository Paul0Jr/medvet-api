package com.medvet;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;

import com.medvet.modules.student.api.StudentWebController;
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
import com.medvet.modules.subject.application.ISubjectService;
import com.medvet.modules.subject.domain.entity.Subject;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;
import com.medvet.shared.config.CustomUserDetails;

class StudentWebControllerTest {

    private MockMvc mockMvc;
    private IStudentService studentService;
    private IStudentSubjectService studentSubjectService;
    private ISubjectService subjectService;
    private CustomUserDetails userDetails;

    @BeforeEach
    void setUp() {
        studentService = mock(IStudentService.class);
        studentSubjectService = mock(IStudentSubjectService.class);
        subjectService = mock(ISubjectService.class);

        StudentWebController controller = new StudentWebController(
                studentService,
                studentSubjectService,
                subjectService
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
    void getPerfil_ShouldReturnPerfilViewWithAllAttributes() throws Exception {
        // Arrange
        StudentResponseDTO studentDTO = new StudentResponseDTO(1L, "João Silva", "joao@email.com", LocalDate.now());
        when(studentService.findByEmail("joao@email.com")).thenReturn(studentDTO);

        Student student = new Student("João Silva", "joao@email.com", "senha123", LocalDate.now(), java.time.LocalDateTime.now());
        student.setId(1L);

        Subject sub1 = new Subject(101, "Anatomia Vet I", 80, 1, false, 4, LocalDate.now(), java.time.LocalDateTime.now());
        sub1.setId(10L);
        Subject sub2 = new Subject(102, "Fisiologia Vet I", 60, 2, false, 3, LocalDate.now(), java.time.LocalDateTime.now());
        sub2.setId(20L);

        List<StudentSubject> progress = List.of(
                new StudentSubject(student, sub1, EnrollmentStatus.CONCLUIDA),
                new StudentSubject(student, sub2, EnrollmentStatus.CURSANDO)
        );
        when(studentSubjectService.getProgress(1L)).thenReturn(progress);

        SubjectResponseDTO rSub1 = new SubjectResponseDTO(10L, 101, "Anatomia Vet I", 80, 1, false, 4, LocalDate.now(), new HashSet<>(), new HashSet<>());
        SubjectResponseDTO rSub2 = new SubjectResponseDTO(20L, 102, "Fisiologia Vet I", 60, 2, false, 3, LocalDate.now(), new HashSet<>(), new HashSet<>());
        SubjectResponseDTO rSub3 = new SubjectResponseDTO(30L, 103, "Optativa I", 40, 3, true, 2, LocalDate.now(), new HashSet<>(), new HashSet<>());
        
        when(subjectService.findAll()).thenReturn(List.of(rSub1, rSub2, rSub3));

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

        verify(studentService, times(1)).findByEmail("joao@email.com");
        verify(studentSubjectService, times(1)).getProgress(1L);
        verify(subjectService, times(1)).findAll();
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
}
