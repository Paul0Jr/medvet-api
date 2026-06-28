package com.medvet;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Arrays;
import java.util.List;

import com.medvet.modules.subject.api.GradeController;
import com.medvet.modules.subject.application.GradePresentationService;
import com.medvet.modules.subject.application.IGradePresentationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import com.medvet.modules.subject.application.IPrerequisiteService;
import com.medvet.modules.subject.application.ISubjectService;
import com.medvet.modules.subject.dto.request.SubjectRequestDTO;
import com.medvet.modules.subject.dto.response.SubjectResponseDTO;
import com.medvet.shared.exception.DuplicateEntityException;
import com.medvet.shared.exception.EntityNotFoundException;
import com.medvet.shared.exception.InvalidOperationException;

class GradeControllerTest {

    private MockMvc mockMvc;
    private ISubjectService subjectService;
    private IPrerequisiteService prerequisiteService;
    private com.medvet.shared.service.ICacheValidationService cacheValidationService;
    private IGradePresentationService gradePresentationService;

    @BeforeEach
    void setUp() {
        subjectService = mock(ISubjectService.class);
        prerequisiteService = mock(IPrerequisiteService.class);
        cacheValidationService = mock(com.medvet.shared.service.ICacheValidationService.class);
        when(cacheValidationService.checkNotModified(any(), any(), any())).thenReturn(false);
        gradePresentationService = new GradePresentationService(subjectService);
        
        GradeController controller = new GradeController(
            subjectService, prerequisiteService, cacheValidationService, gradePresentationService
        );
        
        InternalResourceViewResolver viewResolver = new InternalResourceViewResolver();
        viewResolver.setPrefix("/templates/");
        viewResolver.setSuffix(".html");

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setViewResolvers(viewResolver)
                .build();
    }

    @Test
    void getGrade_ShouldAddSemestersAndSubjectFormToModelAndReturnView() throws Exception {
        // Arrange
        SubjectResponseDTO dto1 = new SubjectResponseDTO(
            1L, 101, "Anatomia I", 60, 1, false, 4, null, null, null
        );
        SubjectResponseDTO dto2 = new SubjectResponseDTO(
            2L, 102, "Citologia", 60, 2, false, 4, null, null, null
        );
        List<SubjectResponseDTO> subjects = Arrays.asList(dto1, dto2);

        when(subjectService.findAll()).thenReturn(subjects);

        // Act & Assert
        mockMvc.perform(get("/grade"))
                .andExpect(status().isOk())
                .andExpect(view().name("grade"))
                .andExpect(model().attributeExists("semesters"))
                .andExpect(model().attributeExists("subjects"))
                .andExpect(model().attributeExists("subjectForm"));
    }

    @Test
    void createSubject_WithValidData_ShouldRedirectAndAddSuccessFlashAttribute() throws Exception {
        // Arrange
        SubjectResponseDTO responseDTO = new SubjectResponseDTO(
            1L, 101, "Anatomia I", 60, 1, false, 4, null, null, null
        );
        when(subjectService.create(any(SubjectRequestDTO.class))).thenReturn(responseDTO);

        // Act & Assert
        mockMvc.perform(post("/grade")
                .param("code", "101")
                .param("name", "Anatomia I")
                .param("workload", "60")
                .param("credits", "4")
                .param("semester", "1")
                .param("optative", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/grade"))
                .andExpect(flash().attribute("successMessage", "Disciplina criada com sucesso!"));

        verify(subjectService, times(1)).create(any(SubjectRequestDTO.class));
    }

    @Test
    void createSubject_WithValidationErrors_ShouldReturnViewAndAddErrorMessage() throws Exception {
        // Arrange
        List<SubjectResponseDTO> subjects = java.util.Collections.emptyList();
        when(subjectService.findAll()).thenReturn(subjects);

        // Act & Assert (missing and empty parameters to trigger validation error)
        mockMvc.perform(post("/grade")
                .param("code", "101")
                .param("name", "") // Invalid blank name
                .param("workload", "")
                .param("credits", "")
                .param("semester", "")
                .param("optative", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("grade"))
                .andExpect(model().attribute("errorMessage", "Erro de validação nos dados fornecidos"))
                .andExpect(model().attributeExists("semesters"))
                .andExpect(model().attributeExists("subjects"));

        verify(subjectService, never()).create(any(SubjectRequestDTO.class));
    }

    @Test
    void createSubject_WithDuplicateCode_ShouldReturnViewAndAddErrorMessage() throws Exception {
        // Arrange
        List<SubjectResponseDTO> subjects = java.util.Collections.emptyList();
        when(subjectService.findAll()).thenReturn(subjects);
        doThrow(new DuplicateEntityException("Disciplina com código 101 já existe"))
                .when(subjectService).create(any(SubjectRequestDTO.class));

        // Act & Assert
        mockMvc.perform(post("/grade")
                .param("code", "101")
                .param("name", "Anatomia I")
                .param("workload", "60")
                .param("credits", "4")
                .param("semester", "1")
                .param("optative", "false"))
                .andExpect(status().isOk())
                .andExpect(view().name("grade"))
                .andExpect(model().attribute("errorMessage", "Disciplina com código 101 já existe"))
                .andExpect(model().attributeExists("semesters"))
                .andExpect(model().attributeExists("subjects"));

        verify(subjectService, times(1)).create(any(SubjectRequestDTO.class));
    }

    @Test
    void associarPrerequisito_WithValidData_ShouldRedirectAndAddSuccessFlashAttribute() throws Exception {
        // Act & Assert
        mockMvc.perform(post("/grade/prerequisito/associar")
                .param("subjectId", "1")
                .param("prerequisiteId", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/grade"))
                .andExpect(flash().attribute("successMessage", "Pré-requisito associado com sucesso!"));

        verify(prerequisiteService, times(1)).addPrerequisite(1L, 2L);
    }

    @Test
    void associarPrerequisito_WithException_ShouldRedirectAndAddErrorFlashAttribute() throws Exception {
        // Arrange
        doThrow(new InvalidOperationException("Uma disciplina não pode ser pré-requisito de si mesma"))
                .when(prerequisiteService).addPrerequisite(1L, 1L);

        // Act & Assert
        mockMvc.perform(post("/grade/prerequisito/associar")
                .param("subjectId", "1")
                .param("prerequisiteId", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/grade"))
                .andExpect(flash().attribute("errorMessage", "Uma disciplina não pode ser pré-requisito de si mesma"));

        verify(prerequisiteService, times(1)).addPrerequisite(1L, 1L);
    }

    @Test
    void desassociarPrerequisito_WithValidData_ShouldRedirectAndAddSuccessFlashAttribute() throws Exception {
        // Act & Assert
        mockMvc.perform(post("/grade/prerequisito/desassociar")
                .param("subjectId", "1")
                .param("prerequisiteId", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/grade"))
                .andExpect(flash().attribute("successMessage", "Pré-requisito desassociado com sucesso!"));

        verify(prerequisiteService, times(1)).removePrerequisite(1L, 2L);
    }

    @Test
    void desassociarPrerequisito_WithException_ShouldRedirectAndAddErrorFlashAttribute() throws Exception {
        // Arrange
        doThrow(new EntityNotFoundException("Disciplina com ID 1 não encontrada"))
                .when(prerequisiteService).removePrerequisite(1L, 2L);

        // Act & Assert
        mockMvc.perform(post("/grade/prerequisito/desassociar")
                .param("subjectId", "1")
                .param("prerequisiteId", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/grade"))
                .andExpect(flash().attribute("errorMessage", "Disciplina com ID 1 não encontrada"));

        verify(prerequisiteService, times(1)).removePrerequisite(1L, 2L);
    }

    @Test
    void updateSubject_WithValidData_ShouldRedirectAndAddSuccessFlashAttribute() throws Exception {
        // Arrange
        SubjectResponseDTO responseDTO = new SubjectResponseDTO(
            1L, 101, "Anatomia I Alterada", 80, 1, false, 4, null, null, null
        );
        when(subjectService.update(eq(1L), any(SubjectRequestDTO.class))).thenReturn(responseDTO);

        // Act & Assert
        mockMvc.perform(post("/grade/editar")
                .param("id", "1")
                .param("code", "101")
                .param("name", "Anatomia I Alterada")
                .param("workload", "80")
                .param("credits", "4")
                .param("semester", "1")
                .param("optative", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/grade"))
                .andExpect(flash().attribute("successMessage", "Disciplina atualizada com sucesso!"));

        verify(subjectService, times(1)).update(eq(1L), any(SubjectRequestDTO.class));
    }

    @Test
    void updateSubject_WithValidationErrors_ShouldReturnViewAndAddErrorMessage() throws Exception {
        // Arrange
        List<SubjectResponseDTO> subjects = java.util.Collections.emptyList();
        when(subjectService.findAll()).thenReturn(subjects);

        // Act & Assert (missing or invalid params)
        mockMvc.perform(post("/grade/editar")
                .param("id", "1")
                .param("code", "")
                .param("name", "") // Blank name
                .param("workload", "")
                .param("credits", "")
                .param("semester", "")
                .param("optative", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("grade"))
                .andExpect(model().attribute("errorMessage", "Erro de validação nos dados fornecidos"))
                .andExpect(model().attributeExists("semesters"))
                .andExpect(model().attributeExists("subjects"));

        verify(subjectService, never()).update(anyLong(), any(SubjectRequestDTO.class));
    }

    @Test
    void getFluxograma_ShouldRedirectToGrade() throws Exception {
        // Act & Assert
        mockMvc.perform(get("/grade/fluxograma"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/grade"));
    }
}

