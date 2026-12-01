package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.domain.Categoria;
import br.edu.ifce.eventif.domain.Perfil;
import br.edu.ifce.eventif.domain.Usuario;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Tela 10. /admin/** exige ROLE_ADMIN (SecurityConfig). */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final CategoriaService categoriaService;
    private final UsuarioService usuarioService;

    public AdminController(CategoriaService categoriaService, UsuarioService usuarioService) {
        this.categoriaService = categoriaService;
        this.usuarioService = usuarioService;
    }

    // ---------- RF03: CRUD de categorias ----------

    @GetMapping("/categorias")
    public String categorias(@RequestParam(required = false) Long editar, Model model) {
        Categoria categoria = editar == null ? new Categoria() : categoriaService.buscar(editar);
        return telaCategorias(model, categoria);
    }

    @PostMapping("/categorias")
    public String salvarCategoria(@Valid @ModelAttribute Categoria categoria, BindingResult result,
                                  Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return telaCategorias(model, categoria);
        }
        boolean nova = categoria.getId() == null;
        try {
            categoriaService.salvar(categoria);
        } catch (RegraNegocioException e) {
            result.rejectValue("nome", "regra", e.getMessage());
            return telaCategorias(model, categoria);
        }
        redirect.addFlashAttribute("sucesso", nova ? "Categoria criada." : "Categoria atualizada.");
        return "redirect:/admin/categorias";
    }

    @PostMapping("/categorias/{id}/excluir")
    public String excluirCategoria(@PathVariable Long id, RedirectAttributes redirect) {
        categoriaService.excluir(id);
        redirect.addFlashAttribute("sucesso", "Categoria excluída.");
        return "redirect:/admin/categorias";
    }

    // ---------- RF04: usuários e perfil de organizador ----------

    @GetMapping("/usuarios")
    public String usuarios(Model model) {
        model.addAttribute("usuarios", usuarioService.listarTodos());
        return "admin/usuarios";
    }

    @PostMapping("/usuarios/{id}/organizador")
    public String alternarOrganizador(@PathVariable Long id, RedirectAttributes redirect) {
        Usuario usuario = usuarioService.alternarOrganizador(id);
        redirect.addFlashAttribute("sucesso", usuario.temPerfil(Perfil.ORGANIZADOR)
                ? usuario.getNome() + " agora é organizador."
                : usuario.getNome() + " voltou a ser participante.");
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/usuarios/{id}/ativo")
    public String alternarAtivo(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        Usuario usuario = usuarioService.alternarAtivo(id, auth.getName());
        redirect.addFlashAttribute("sucesso", usuario.getNome()
                + (usuario.isAtivo() ? " foi reativado." : " foi desativado."));
        return "redirect:/admin/usuarios";
    }

    private String telaCategorias(Model model, Categoria categoria) {
        model.addAttribute("categoria", categoria);
        model.addAttribute("categorias", categoriaService.listar());
        return "admin/categorias";
    }
}
