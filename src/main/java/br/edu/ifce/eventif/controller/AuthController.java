package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.dto.CadastroForm;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final UsuarioService usuarioService;

    public AuthController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    /** RF02 – o POST /login é processado pelo filtro do Spring Security. */
    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }

    @GetMapping("/cadastro")
    public String cadastroForm(Model model) {
        model.addAttribute("cadastroForm", new CadastroForm());
        return "auth/cadastro";
    }

    /** RF01 */
    @PostMapping("/cadastro")
    public String cadastrar(@Valid @ModelAttribute CadastroForm cadastroForm, BindingResult result,
                            RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return "auth/cadastro";
        }
        try {
            usuarioService.cadastrar(cadastroForm);
        } catch (RegraNegocioException e) {
            result.reject("regra", e.getMessage());
            return "auth/cadastro";
        }
        redirect.addFlashAttribute("sucesso", "Conta criada! Entre com seu email e senha.");
        return "redirect:/login";
    }
}
