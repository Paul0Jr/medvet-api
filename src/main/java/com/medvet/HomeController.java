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
    public String confirmacao(
            @org.springframework.web.bind.annotation.RequestParam(value = "email", required = false) String email,
            @org.springframework.web.bind.annotation.RequestParam(value = "token", required = false) String token,
            Model model,
            RedirectAttributes redirectAttributes) {
        
        model.addAttribute("email", email);
        
        if (token != null && !token.trim().isEmpty()) {
            try {
                boolean activated = studentService.activateAccount(token);
                if (activated) {
                    redirectAttributes.addFlashAttribute("successMessage", "Sua conta foi ativada com sucesso! Faça login para continuar.");
                    return "redirect:/login";
                } else {
                    model.addAttribute("errorMessage", "O link de confirmação é inválido ou já expirou. Por favor, cadastre-se novamente para receber um novo link.");
                    return "confirmacao";
                }
            } catch (com.medvet.shared.exception.ValidationException | com.medvet.shared.exception.EntityNotFoundException e) {
                model.addAttribute("errorMessage", e.getMessage());
                return "confirmacao";
            } catch (Exception e) {
                model.addAttribute("errorMessage", "Ocorreu um erro ao processar a ativação da sua conta. Por favor, tente novamente.");
                return "confirmacao";
            }
        }
        
        return "confirmacao";
    }
    
    @org.springframework.web.bind.annotation.PostMapping("/confirmacao/reenviar")
    public String reenviarConfirmacao(
            @org.springframework.web.bind.annotation.RequestParam("email") String email,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            studentService.resendVerificationEmail(email);
            redirectAttributes.addFlashAttribute("successMessage", "Um novo link de confirmação foi enviado para o seu e-mail.");
            return "redirect:/confirmacao?email=" + email.trim();
        } catch (Exception e) {
            model.addAttribute("email", email);
            model.addAttribute("errorMessage", e.getMessage());
            return "confirmacao";
        }
    }

    @GetMapping("/recuperar-senha")
    public String recuperarSenha() {
        return "recuperar-senha";
    }

    @PostMapping("/recuperar-senha")
    public String dispararRecuperacao(
            @org.springframework.web.bind.annotation.RequestParam("email") String email,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            studentService.sendRecoveryEmail(email);
            redirectAttributes.addFlashAttribute("successMessage", "E-mail de recuperação enviado com sucesso! Verifique sua caixa de entrada.");
            return "redirect:/login";
        } catch (com.medvet.shared.exception.EntityNotFoundException e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("email", email);
            return "recuperar-senha";
        } catch (com.medvet.shared.exception.ValidationException e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("email", email);
            return "recuperar-senha";
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Erro ao processar a recuperação: " + e.getMessage());
            model.addAttribute("email", email);
            return "recuperar-senha";
        }
    }

    @GetMapping("/redefinir-senha")
    public String redefinirSenha(
            @org.springframework.web.bind.annotation.RequestParam("token") String token,
            Model model) {
        model.addAttribute("token", token);
        return "redefinir-senha";
    }

    @PostMapping("/redefinir-senha")
    public String salvarNovaSenha(
            @org.springframework.web.bind.annotation.RequestParam("token") String token,
            @org.springframework.web.bind.annotation.RequestParam("password") String password,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            studentService.resetPassword(token, password);
            redirectAttributes.addFlashAttribute("successMessage", "Senha redefinida com sucesso! Faça login com suas novas credenciais.");
            return "redirect:/login";
        } catch (com.medvet.shared.exception.ValidationException e) {
            model.addAttribute("token", token);
            model.addAttribute("errorMessage", e.getMessage());
            return "redefinir-senha";
        } catch (Exception e) {
            model.addAttribute("token", token);
            model.addAttribute("errorMessage", "Erro ao redefinir a senha: " + e.getMessage());
            return "redefinir-senha";
        }
    }
}
