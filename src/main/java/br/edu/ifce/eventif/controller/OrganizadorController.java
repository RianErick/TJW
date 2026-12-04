package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.domain.Atividade;
import br.edu.ifce.eventif.domain.Evento;
import br.edu.ifce.eventif.domain.TipoAtividade;
import br.edu.ifce.eventif.dto.AtividadeForm;
import br.edu.ifce.eventif.dto.EventoForm;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.service.AtividadeService;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.EventoService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Set;

/**
 * Área do organizador. A URL /organizador/** já exige ROLE_ORGANIZADOR (SecurityConfig);
 * a checagem de dono do evento (RS05) fica nos services.
 */
@Controller
@RequestMapping("/organizador")
public class OrganizadorController {

    private final EventoService eventoService;
    private final AtividadeService atividadeService;
    private final CategoriaService categoriaService;

    public OrganizadorController(EventoService eventoService, AtividadeService atividadeService,
                                 CategoriaService categoriaService) {
        this.eventoService = eventoService;
        this.atividadeService = atividadeService;
        this.categoriaService = categoriaService;
    }

    // ===================== Eventos (RF05, RF06) =====================

    /** Tela 6 */
    @GetMapping("/eventos")
    public String meusEventos(Authentication auth, Model model) {
        model.addAttribute("eventos", eventoService.listarDoOrganizador(auth.getName()));
        return "organizador/eventos";
    }

    /** Tela 7 */
    @GetMapping("/eventos/novo")
    public String novoEvento(Model model) {
        return formularioEvento(model, new EventoForm(), null);
    }

    @PostMapping("/eventos")
    public String criarEvento(@Valid @ModelAttribute EventoForm eventoForm, BindingResult result,
                              Authentication auth, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return formularioEvento(model, eventoForm, null);
        }
        try {
            Evento evento = eventoService.criar(eventoForm, auth.getName());
            redirect.addFlashAttribute("sucesso",
                    "Evento criado como rascunho. Cadastre as atividades e depois publique.");
            return "redirect:/organizador/eventos/" + evento.getId() + "/atividades";
        } catch (RegraNegocioException e) {
            result.reject("regra", e.getMessage());
            return formularioEvento(model, eventoForm, null);
        }
    }

    @GetMapping("/eventos/{id}/editar")
    public String editarEvento(@PathVariable Long id, Authentication auth, Model model) {
        Evento evento = eventoService.buscarDoOrganizador(id, auth.getName());
        return formularioEvento(model, EventoForm.de(evento), evento);
    }

    @PostMapping("/eventos/{id}")
    public String atualizarEvento(@PathVariable Long id, @Valid @ModelAttribute EventoForm eventoForm,
                                  BindingResult result, Authentication auth, Model model,
                                  RedirectAttributes redirect) {
        Evento evento = eventoService.buscarDoOrganizador(id, auth.getName());
        if (result.hasErrors()) {
            return formularioEvento(model, eventoForm, evento);
        }
        try {
            eventoService.atualizar(id, eventoForm, auth.getName());
        } catch (RegraNegocioException e) {
            result.reject("regra", e.getMessage());
            return formularioEvento(model, eventoForm, evento);
        }
        redirect.addFlashAttribute("sucesso", "Evento atualizado.");
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/eventos/{id}/excluir")
    public String excluirEvento(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        eventoService.excluir(id, auth.getName());
        redirect.addFlashAttribute("sucesso", "Evento excluído.");
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/eventos/{id}/publicar")
    public String publicar(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        Evento evento = eventoService.publicar(id, auth.getName());
        redirect.addFlashAttribute("sucesso", "\"" + evento.getTitulo() + "\" foi publicado e já aceita inscrições.");
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/eventos/{id}/encerrar")
    public String encerrar(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        Evento evento = eventoService.encerrar(id, auth.getName());
        redirect.addFlashAttribute("sucesso",
                "\"" + evento.getTitulo() + "\" foi encerrado. Os certificados estão liberados.");
        return "redirect:/organizador/eventos";
    }

    // ===================== Atividades (RF07) =====================

    /** Tela 8 (lista) */
    @GetMapping("/eventos/{eventoId}/atividades")
    public String atividades(@PathVariable Long eventoId, Authentication auth, Model model) {
        model.addAttribute("evento", eventoService.buscarDoOrganizador(eventoId, auth.getName()));
        return "organizador/atividades";
    }

    /** Tela 8 (formulário) */
    @GetMapping("/eventos/{eventoId}/atividades/nova")
    public String novaAtividade(@PathVariable Long eventoId, Authentication auth, Model model) {
        Evento evento = eventoService.buscarDoOrganizador(eventoId, auth.getName());
        return formularioAtividade(model, atividadeService.sugerirHorario(evento), evento, null);
    }

    @PostMapping("/eventos/{eventoId}/atividades")
    public String criarAtividade(@PathVariable Long eventoId, @Valid @ModelAttribute AtividadeForm atividadeForm,
                                 BindingResult result, Authentication auth, Model model,
                                 RedirectAttributes redirect) {
        Evento evento = eventoService.buscarDoOrganizador(eventoId, auth.getName());
        if (result.hasErrors()) {
            return formularioAtividade(model, atividadeForm, evento, null);
        }
        try {
            atividadeService.criar(eventoId, atividadeForm, auth.getName());
        } catch (RegraNegocioException e) {
            result.reject("regra", e.getMessage());
            return formularioAtividade(model, atividadeForm, evento, null);
        }
        redirect.addFlashAttribute("sucesso", "Atividade cadastrada.");
        return "redirect:/organizador/eventos/" + eventoId + "/atividades";
    }

    @GetMapping("/atividades/{id}/editar")
    public String editarAtividade(@PathVariable Long id, Authentication auth, Model model) {
        Atividade atividade = atividadeService.buscarDoOrganizador(id, auth.getName());
        return formularioAtividade(model, AtividadeForm.de(atividade), atividade.getEvento(), atividade);
    }

    @PostMapping("/atividades/{id}")
    public String atualizarAtividade(@PathVariable Long id, @Valid @ModelAttribute AtividadeForm atividadeForm,
                                     BindingResult result, Authentication auth, Model model,
                                     RedirectAttributes redirect) {
        Atividade atividade = atividadeService.buscarDoOrganizador(id, auth.getName());
        if (result.hasErrors()) {
            return formularioAtividade(model, atividadeForm, atividade.getEvento(), atividade);
        }
        try {
            atividadeService.atualizar(id, atividadeForm, auth.getName());
        } catch (RegraNegocioException e) {
            result.reject("regra", e.getMessage());
            return formularioAtividade(model, atividadeForm, atividade.getEvento(), atividade);
        }
        redirect.addFlashAttribute("sucesso", "Atividade atualizada.");
        return "redirect:/organizador/eventos/" + atividade.getEvento().getId() + "/atividades";
    }

    @PostMapping("/atividades/{id}/excluir")
    public String excluirAtividade(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        Long eventoId = atividadeService.excluir(id, auth.getName());
        redirect.addFlashAttribute("sucesso", "Atividade excluída.");
        return "redirect:/organizador/eventos/" + eventoId + "/atividades";
    }

    // ===================== Inscritos e presença (RF08) =====================

    /** Tela 9 */
    @GetMapping("/atividades/{id}/inscritos")
    public String inscritos(@PathVariable Long id, Authentication auth, Model model) {
        Atividade atividade = atividadeService.buscarDoOrganizador(id, auth.getName());
        var inscricoes = atividadeService.listarInscritos(id, auth.getName());
        model.addAttribute("atividade", atividade);
        model.addAttribute("inscricoes", inscricoes);
        model.addAttribute("inscricoesConfirmadas", inscricoes.stream()
                .filter(inscricao -> !inscricao.isNaListaDeEspera()).count());
        model.addAttribute("inscritosListaDeEspera", inscricoes.stream()
                .filter(inscricao -> inscricao.isNaListaDeEspera()).count());
        return "organizador/inscritos";
    }

    @PostMapping("/atividades/{id}/presenca")
    public String registrarPresenca(@PathVariable Long id,
                                    @RequestParam(name = "presentes", required = false) Set<Long> presentes,
                                    Authentication auth, RedirectAttributes redirect) {
        atividadeService.registrarPresenca(id, presentes == null ? Set.of() : presentes, auth.getName());
        redirect.addFlashAttribute("sucesso", "Presença registrada.");
        return "redirect:/organizador/atividades/" + id + "/inscritos";
    }

    private String formularioEvento(Model model, EventoForm form, Evento evento) {
        model.addAttribute("eventoForm", form);
        model.addAttribute("evento", evento);
        model.addAttribute("categorias", categoriaService.listar());
        return "organizador/evento-form";
    }

    private String formularioAtividade(Model model, AtividadeForm form, Evento evento, Atividade atividade) {
        model.addAttribute("atividadeForm", form);
        model.addAttribute("evento", evento);
        model.addAttribute("atividade", atividade);
        model.addAttribute("tipos", TipoAtividade.values());
        return "organizador/atividade-form";
    }
}
