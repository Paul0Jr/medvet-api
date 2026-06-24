package com.medvet.modules.student.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medvet.modules.student.application.IStudentSubjectService;
import com.medvet.modules.student.domain.entity.EnrollmentStatus;
import com.medvet.modules.student.domain.entity.Student;
import com.medvet.modules.student.domain.entity.StudentSubject;
import com.medvet.modules.student.dto.request.StudentProgressRequestDTO;
import com.medvet.modules.student.infrastructure.repository.StudentRepository;
import com.medvet.modules.subject.domain.entity.Subject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class StudentProgressControllerTest {

    private MockMvc mockMvc;
    private IStudentSubjectService studentSubjectService;
    private StudentRepository studentRepository;
    private ObjectMapper objectMapper;

    private Student student;
    private Subject subject;

    @BeforeEach
    void setUp() {
        studentSubjectService = mock(IStudentSubjectService.class);
        studentRepository = mock(StudentRepository.class);
        objectMapper = new ObjectMapper();

        student = new Student("João", "joao@email.com", "senha123", LocalDate.now(), LocalDateTime.now());
        student.setId(1L);

        subject = new Subject(101, "Anatomia I", 60, 1, false, 4, LocalDate.now(), LocalDateTime.now());
        subject.setId(10L);

        StudentProgressController controller = new StudentProgressController(studentSubjectService, studentRepository);

        // Custom resolver to mock the authenticated UserDetails
        HandlerMethodArgumentResolver mockUserResolver = new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter parameter) {
                return parameter.hasParameterAnnotation(AuthenticationPrincipal.class);
            }

            @Override
            public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                          NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
                return new User("joao@email.com", "password", List.of(new SimpleGrantedAuthority("ROLE_STUDENT")));
            }
        };

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setCustomArgumentResolvers(mockUserResolver)
                .build();
    }

    @Test
    void associateSubject_ShouldReturnOkAndProgressDTO() throws Exception {
        StudentProgressRequestDTO requestDTO = new StudentProgressRequestDTO(10L, EnrollmentStatus.CURSANDO);
        StudentSubject progress = new StudentSubject(student, subject, EnrollmentStatus.CURSANDO);
        progress.setId(100L);

        when(studentRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));
        when(studentSubjectService.associateSubject(1L, 10L, EnrollmentStatus.CURSANDO)).thenReturn(progress);

        mockMvc.perform(post("/api/students/me/subjects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.subjectId").value(10))
                .andExpect(jsonPath("$.subjectName").value("Anatomia I"))
                .andExpect(jsonPath("$.subjectCode").value(101))
                .andExpect(jsonPath("$.status").value("CURSANDO"));

        verify(studentSubjectService, times(1)).associateSubject(1L, 10L, EnrollmentStatus.CURSANDO);
    }

    @Test
    void disassociateSubject_ShouldReturnNoContent() throws Exception {
        when(studentRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));
        doNothing().when(studentSubjectService).disassociateSubject(1L, 10L);

        mockMvc.perform(delete("/api/students/me/subjects/10"))
                .andExpect(status().isNoContent());

        verify(studentSubjectService, times(1)).disassociateSubject(1L, 10L);
    }

    @Test
    void getProgress_ShouldReturnListOfProgressDTOs() throws Exception {
        StudentSubject progress = new StudentSubject(student, subject, EnrollmentStatus.CONCLUIDA);
        progress.setId(100L);

        when(studentRepository.findByEmail("joao@email.com")).thenReturn(Optional.of(student));
        when(studentSubjectService.getProgress(1L)).thenReturn(List.of(progress));

        mockMvc.perform(get("/api/students/me/subjects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(100))
                .andExpect(jsonPath("$[0].subjectId").value(10))
                .andExpect(jsonPath("$[0].subjectName").value("Anatomia I"))
                .andExpect(jsonPath("$[0].status").value("CONCLUIDA"));

        verify(studentSubjectService, times(1)).getProgress(1L);
    }
}
