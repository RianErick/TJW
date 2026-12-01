package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.domain.Evento;
import br.edu.ifce.eventif.domain.Inscricao;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.EventoService;
import br.edu.ifce.eventif.service.InscricaoService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

@Controller
public class PublicoController {

    private final EventoService eventoService;
    private final CategoriaService categoriaService;
    private final InscricaoService inscricaoService;

    public PublicoController(EventoService eventoService, CategoriaService categoriaService,
                             InscricaoService inscricaoService) {
        this.eventoService = eventoService;
        this.categoriaService = categoriaService;
        this.inscricaoService = inscricaoService;
    }

    /** RF09 – tela 1 */
    @GetMapping("/")
    public String inicio(@RequestParam(required = false) Long categoria,
                         @RequestParam(defaultValue = "0") int pagina,
                         Model model) {
        model.addAttribute("pagina", eventoService.listarPublicados(categoria, pagina));
        model.addAttribute("categorias", categoriaService.listar());
        model.addAttribute("categoriaSelecionada", categoria);
        return "index";
    }

    /** RF10 – tela 2 */
    @GetMapping("/eventos/{id}")
    public String detalhe(@PathVariable Long id, Authentication authentication, Model model) {
        Evento evento = eventoService.buscarVisivel(id);
        Map<Long, Inscricao> minhas = Map.of();
        if (authentication != null && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_PARTICIPANTE"))) {
            minhas = inscricaoService.inscricoesDoUsuarioNoEvento(authentication.getName(), evento);
        }
        model.addAttribute("evento", evento);
        model.addAttribute("minhasInscricoes", minhas);
        return "eventos/detalhe";
    }
}
