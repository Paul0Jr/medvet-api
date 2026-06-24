package com.medvet;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import com.medvet.modules.student.application.IStudentService;
import com.medvet.modules.student.dto.request.StudentRequestDTO;
import com.medvet.modules.student.dto.response.StudentResponseDTO;
import com.medvet.shared.exception.DuplicateEntityException;

class HomeControllerTest {

    private MockMvc mockMvc;
    private IStudentService studentService;

    @BeforeEach
    void setUp() {
        studentService = mock(IStudentService.class);
        HomeController controller = new HomeController(studentService);

        InternalResourceViewResolver viewResolver = new InternalResourceViewResolver();
        viewResolver.setPrefix("/templates/");
        viewResolver.setSuffix(".html");

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setViewResolvers(viewResolver)
                .build();
    }

    @Test
    void getHome_ShouldReturnHomeView() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("home"));
    }

    @Test
    void getGrupos_ShouldReturnGruposView() throws Exception {
        mockMvc.perform(get("/grupos"))
                .andExpect(status().isOk())
                .andExpect(view().name("grupos"));
    }

    @Test
    void getLogin_ShouldReturnLoginView() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));
    }

    @Test
    void getCadastro_ShouldReturnCadastroViewAndAddFormToModel() throws Exception {
        mockMvc.perform(get("/cadastro"))
                .andExpect(status().isOk())
                .andExpect(view().name("cadastro"))
                .andExpect(model().attributeExists("studentForm"));
    }

    @Test
    void registrarEstudante_WithValidData_ShouldRedirectToLoginWithSuccessMessage() throws Exception {
        // Arrange
        StudentResponseDTO responseDTO = new StudentResponseDTO(1L, "João Silva", "joao@email.com", java.time.LocalDate.now());
        when(studentService.create(any(StudentRequestDTO.class))).thenReturn(responseDTO);

        // Act & Assert
        mockMvc.perform(post("/cadastro")
                .param("name", "João Silva")
                .param("email", "joao@email.com")
                .param("password", "senhaSegura123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("successMessage", "Conta criada com sucesso! Faça login para continuar."));

        verify(studentService, times(1)).create(any(StudentRequestDTO.class));
    }

    @Test
    void registrarEstudante_WithValidationErrors_ShouldReturnCadastroViewWithErrorMessage() throws Exception {
        // Act & Assert (missing or invalid params, like password shorter than 8)
        mockMvc.perform(post("/cadastro")
                .param("name", "")
                .param("email", "email-invalido")
                .param("password", "123"))
                .andExpect(status().isOk())
                .andExpect(view().name("cadastro"))
                .andExpect(model().attribute("errorMessage", "Erro de validação no formulário."));

        verify(studentService, never()).create(any(StudentRequestDTO.class));
    }

    @Test
    void registrarEstudante_WithDuplicateEmail_ShouldReturnCadastroViewWithErrorMessage() throws Exception {
        // Arrange
        doThrow(new DuplicateEntityException("Já existe uma conta com este e-mail."))
                .when(studentService).create(any(StudentRequestDTO.class));

        // Act & Assert
        mockMvc.perform(post("/cadastro")
                .param("name", "João Silva")
                .param("email", "joao@email.com")
                .param("password", "senhaSegura123"))
                .andExpect(status().isOk())
                .andExpect(view().name("cadastro"))
                .andExpect(model().attribute("errorMessage", "Já existe uma conta com este e-mail."));

        verify(studentService, times(1)).create(any(StudentRequestDTO.class));
    }
}
