package com.medvet;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import com.medvet.modules.professor.api.ProfessorWebController;
import com.medvet.modules.professor.application.IProfessorPresentationService;
import com.medvet.modules.professor.application.ProfessorPresentationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import com.medvet.modules.professor.application.IProfessorService;
import com.medvet.modules.professor.dto.request.ProfessorRequestDTO;
import com.medvet.modules.professor.dto.response.ProfessorResponseDTO;
import com.medvet.modules.subject.application.ISubjectAssignmentService;
import com.medvet.modules.subject.application.ISubjectService;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;
import com.medvet.shared.exception.DuplicateEntityException;

class ProfessorWebControllerTest {

    private MockMvc mockMvc;
    private IProfessorService professorService;
    private ISubjectService subjectService;
    private ISubjectAssignmentService assignmentService;
    private com.medvet.shared.service.ICacheValidationService cacheValidationService;
    private IProfessorPresentationService professorPresentationService;

    @BeforeEach
    void setUp() {
        professorService = mock(IProfessorService.class);
        subjectService = mock(ISubjectService.class);
        assignmentService = mock(ISubjectAssignmentService.class);
        cacheValidationService = mock(com.medvet.shared.service.ICacheValidationService.class);
        when(cacheValidationService.checkNotModified(any(), any(), any())).thenReturn(false);
        professorPresentationService = new ProfessorPresentationService(professorService, subjectService);
        
        ProfessorWebController controller = new ProfessorWebController(
                professorService, assignmentService, cacheValidationService, professorPresentationService
        );

        InternalResourceViewResolver viewResolver = new InternalResourceViewResolver();
        viewResolver.setPrefix("/templates/");
        viewResolver.setSuffix(".html");

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setViewResolvers(viewResolver)
                .build();
    }

    @Test
    void listProfessors_ShouldAddAttributesAndReturnView() throws Exception {
        // Arrange
        List<ProfessorResponseDTO> professors = Collections.singletonList(
                new ProfessorResponseDTO(1L, 1001, "Professor Silva", "Doutor", "Adjunto", "silva@medvet.edu", LocalDate.now(), Collections.emptySet())
        );
        List<SubjectResponseDTO> subjects = Collections.singletonList(
                new SubjectResponseDTO(1L, 101, "Anatomia I", 60, 1, false, 4, null, null, null)
        );

        when(professorService.findAllWithSubjects()).thenReturn(professors);
        when(subjectService.findAll()).thenReturn(subjects);

        // Act & Assert
        mockMvc.perform(get("/professores"))
                .andExpect(status().isOk())
                .andExpect(view().name("professores"))
                .andExpect(model().attribute("professors", professors))
                .andExpect(model().attribute("subjects", subjects))
                .andExpect(model().attributeExists("professorForm"));
    }

    @Test
    void createProfessor_WithValidData_ShouldRedirectAndAddSuccessFlashAttribute() throws Exception {
        // Arrange
        ProfessorResponseDTO responseDTO = new ProfessorResponseDTO(1L, 1001, "Professor Silva", "Doutor", "Adjunto", "silva@medvet.edu", LocalDate.now(), Collections.emptySet());
        when(professorService.create(any(ProfessorRequestDTO.class))).thenReturn(responseDTO);

        // Act & Assert
        mockMvc.perform(post("/professores")
                .param("code", "1001")
                .param("name", "Professor Silva")
                .param("status", "Doutor")
                .param("position", "Adjunto")
                .param("email", "silva@medvet.edu"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/professores"))
                .andExpect(flash().attribute("successMessage", "Professor criado com sucesso!"));

        verify(professorService, times(1)).create(any(ProfessorRequestDTO.class));
    }

    @Test
    void createProfessor_WithValidationErrors_ShouldReturnViewAndAddErrorMessage() throws Exception {
        // Arrange
        List<ProfessorResponseDTO> professors = Collections.emptyList();
        List<SubjectResponseDTO> subjects = Collections.emptyList();
        when(professorService.findAllWithSubjects()).thenReturn(professors);
        when(subjectService.findAll()).thenReturn(subjects);

        // Act & Assert (Missing name to trigger validation error)
        mockMvc.perform(post("/professores")
                .param("code", "1001")
                .param("name", "")
                .param("status", "Doutor")
                .param("position", "Adjunto")
                .param("email", "silva@medvet.edu"))
                .andExpect(status().isOk())
                .andExpect(view().name("professores"))
                .andExpect(model().attribute("errorMessage", "Erro de validação nos dados fornecidos"))
                .andExpect(model().attribute("professors", professors))
                .andExpect(model().attribute("subjects", subjects));

        verify(professorService, never()).create(any(ProfessorRequestDTO.class));
    }

    @Test
    void createProfessor_WithInvalidPosition_ShouldReturnViewAndAddErrorMessage() throws Exception {
        // Arrange
        List<ProfessorResponseDTO> professors = Collections.emptyList();
        List<SubjectResponseDTO> subjects = Collections.emptyList();
        when(professorService.findAllWithSubjects()).thenReturn(professors);
        when(subjectService.findAll()).thenReturn(subjects);

        // Act & Assert (Invalid position 'Titular' to trigger pattern validation error)
        mockMvc.perform(post("/professores")
                .param("code", "1001")
                .param("name", "Professor Silva")
                .param("status", "Doutor")
                .param("position", "Titular")
                .param("email", "silva@medvet.edu"))
                .andExpect(status().isOk())
                .andExpect(view().name("professores"))
                .andExpect(model().attribute("errorMessage", "Erro de validação nos dados fornecidos"))
                .andExpect(model().attribute("professors", professors))
                .andExpect(model().attribute("subjects", subjects));

        verify(professorService, never()).create(any(ProfessorRequestDTO.class));
    }

    @Test
    void createProfessor_WithDuplicateCode_ShouldReturnViewAndAddErrorMessage() throws Exception {
        // Arrange
        List<ProfessorResponseDTO> professors = Collections.emptyList();
        List<SubjectResponseDTO> subjects = Collections.emptyList();
        when(professorService.findAllWithSubjects()).thenReturn(professors);
        when(subjectService.findAll()).thenReturn(subjects);
        doThrow(new DuplicateEntityException("Professor com código 1001 já existe"))
                .when(professorService).create(any(ProfessorRequestDTO.class));

        // Act & Assert
        mockMvc.perform(post("/professores")
                .param("code", "1001")
                .param("name", "Professor Silva")
                .param("status", "Doutor")
                .param("position", "Adjunto")
                .param("email", "silva@medvet.edu"))
                .andExpect(status().isOk())
                .andExpect(view().name("professores"))
                .andExpect(model().attribute("errorMessage", "Professor com código 1001 já existe"))
                .andExpect(model().attribute("professors", professors))
                .andExpect(model().attribute("subjects", subjects));

        verify(professorService, times(1)).create(any(ProfessorRequestDTO.class));
    }

    @Test
    void assignSubject_WithValidData_ShouldRedirectAndAddSuccessFlashAttribute() throws Exception {
        // Arrange & Act & Assert
        mockMvc.perform(post("/professores/associar")
                .param("professorId", "1")
                .param("subjectId", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/professores"))
                .andExpect(flash().attribute("successMessage", "Disciplina associada com sucesso!"));

        verify(assignmentService, times(1)).assignSubject(1L, 2L);
    }

    @Test
    void assignSubject_WithException_ShouldRedirectAndAddErrorFlashAttribute() throws Exception {
        // Arrange
        doThrow(new RuntimeException("Erro genérico")).when(assignmentService).assignSubject(1L, 2L);

        // Act & Assert
        mockMvc.perform(post("/professores/associar")
                .param("professorId", "1")
                .param("subjectId", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/professores"))
                .andExpect(flash().attribute("errorMessage", "Erro ao associar disciplina: Erro genérico"));

        verify(assignmentService, times(1)).assignSubject(1L, 2L);
    }

    @Test
    void unassignSubject_WithValidData_ShouldRedirectAndAddSuccessFlashAttribute() throws Exception {
        // Arrange & Act & Assert
        mockMvc.perform(post("/professores/desassociar")
                .param("professorId", "1")
                .param("subjectId", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/professores"))
                .andExpect(flash().attribute("successMessage", "Disciplina desassociada com sucesso!"));

        verify(assignmentService, times(1)).unassignSubject(1L, 2L);
    }

    @Test
    void unassignSubject_WithException_ShouldRedirectAndAddErrorFlashAttribute() throws Exception {
        // Arrange
        doThrow(new RuntimeException("Erro genérico")).when(assignmentService).unassignSubject(1L, 2L);

        // Act & Assert
        mockMvc.perform(post("/professores/desassociar")
                .param("professorId", "1")
                .param("subjectId", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/professores"))
                .andExpect(flash().attribute("errorMessage", "Erro ao desassociar disciplina: Erro genérico"));

        verify(assignmentService, times(1)).unassignSubject(1L, 2L);
    }

    @Test
    void updateProfessor_WithValidData_ShouldRedirectAndAddSuccessFlashAttribute() throws Exception {
        // Arrange
        ProfessorResponseDTO responseDTO = new ProfessorResponseDTO(1L, 1001, "Professor Silva Alterado", "Doutor", "Adjunto", "silva.alterado@medvet.edu", LocalDate.now(), Collections.emptySet());
        when(professorService.update(eq(1L), any(ProfessorRequestDTO.class))).thenReturn(responseDTO);

        // Act & Assert
        mockMvc.perform(post("/professores/editar")
                .param("id", "1")
                .param("code", "1001")
                .param("name", "Professor Silva Alterado")
                .param("status", "Doutor")
                .param("position", "Adjunto")
                .param("email", "silva.alterado@medvet.edu"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/professores"))
                .andExpect(flash().attribute("successMessage", "Professor atualizado com sucesso!"));

        verify(professorService, times(1)).update(eq(1L), any(ProfessorRequestDTO.class));
    }

    @Test
    void updateProfessor_WithValidationErrors_ShouldReturnViewAndAddErrorMessage() throws Exception {
        // Arrange
        List<ProfessorResponseDTO> professors = Collections.emptyList();
        List<SubjectResponseDTO> subjects = Collections.emptyList();
        when(professorService.findAllWithSubjects()).thenReturn(professors);
        when(subjectService.findAll()).thenReturn(subjects);

        // Act & Assert (Blank name to trigger validation errors)
        mockMvc.perform(post("/professores/editar")
                .param("id", "1")
                .param("code", "1001")
                .param("name", "") // Blank name
                .param("status", "Doutor")
                .param("position", "Adjunto")
                .param("email", "silva@medvet.edu"))
                .andExpect(status().isOk())
                .andExpect(view().name("professores"))
                .andExpect(model().attribute("errorMessage", "Erro de validação nos dados fornecidos"))
                .andExpect(model().attributeExists("professors"))
                .andExpect(model().attributeExists("subjects"));

        verify(professorService, never()).update(anyLong(), any(ProfessorRequestDTO.class));
    }
}
