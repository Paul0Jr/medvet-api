package com.medvet;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.medvet.modules.student.application.IStudentService;
import com.medvet.modules.student.dto.request.StudentRequestDTO;
import com.medvet.shared.exception.DuplicateEntityException;

import jakarta.validation.Valid;

@Controller
public class HomeController {

    private final IStudentService studentService;

    public HomeController(IStudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping("/")
    public String home() {
        return "home";
    }

    @GetMapping("/grupos")
    public String grupos() {
        return "grupos";
    }

    @GetMapping("/links-uteis")
    public String linksUteis() {
        return "links-uteis";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/cadastro")
    public String cadastro(Model model) {
        model.addAttribute("studentForm", new StudentRequestDTO("", "", ""));
        return "cadastro";
    }

    @PostMapping("/cadastro")
    public String registrarEstudante(
            @ModelAttribute("studentForm") @Valid StudentRequestDTO form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        
        if (bindingResult.hasErrors()) {
            model.addAttribute("errorMessage", "Erro de validação no formulário.");
            return "cadastro";
        }
        
        try {
            studentService.create(form);
            redirectAttributes.addFlashAttribute("successMessage", "Cadastro realizado com sucesso! Enviamos um código de verificação para o seu e-mail.");
            return "redirect:/confirmacao?email=" + form.email();
        } catch (DuplicateEntityException e) {
            model.addAttribute("errorMessage", "Já existe uma conta com este e-mail.");
            return "cadastro";
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Erro ao criar conta: " + e.getMessage());
            return "cadastro";
        }
    }

    @GetMapping("/confirmacao")
    public String confirmacao(@org.springframework.web.bind.annotation.RequestParam("email") String email, Model model) {
        model.addAttribute("email", email);
        return "confirmacao";
    }

    @PostMapping("/confirmacao")
    public String confirmarCodigo(
            @org.springframework.web.bind.annotation.RequestParam("email") String email,
            @org.springframework.web.bind.annotation.RequestParam("code") String code,
            Model model,
            RedirectAttributes redirectAttributes) {
        
        boolean activated = studentService.activateAccount(email, code);
        if (activated) {
            redirectAttributes.addFlashAttribute("successMessage", "Sua conta foi ativada com sucesso! Faça login para continuar.");
            return "redirect:/login";
        } else {
            model.addAttribute("email", email);
            model.addAttribute("errorMessage", "Código de verificação inválido ou expirado. Tente novamente.");
            return "confirmacao";
        }
    }
}
