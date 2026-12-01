package br.edu.ifce.eventif.config;

import br.edu.ifce.eventif.domain.*;
import br.edu.ifce.eventif.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * RT04 + RS07: dados de exemplo carregados na subida da aplicação.
 * É idempotente: rodar de novo não duplica nada.
 */
@Component
public class DataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

    private final PerfilRepository perfilRepository;
    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final EventoRepository eventoRepository;
    private final InscricaoRepository inscricaoRepository;
    private final PasswordEncoder passwordEncoder;

    public DataLoader(PerfilRepository perfilRepository, UsuarioRepository usuarioRepository,
                      CategoriaRepository categoriaRepository, EventoRepository eventoRepository,
                      InscricaoRepository inscricaoRepository, PasswordEncoder passwordEncoder) {
        this.perfilRepository = perfilRepository;
        this.usuarioRepository = usuarioRepository;
        this.categoriaRepository = categoriaRepository;
        this.eventoRepository = eventoRepository;
        this.inscricaoRepository = inscricaoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Perfil participante = perfil(Perfil.PARTICIPANTE);
        Perfil organizador = perfil(Perfil.ORGANIZADOR);
        Perfil admin = perfil(Perfil.ADMIN);

        usuario("Administrador", "admin@eventif.com", "admin123", admin);
        Usuario maria = usuario("Maria Organizadora", "organizador@eventif.com", "org123", organizador);
        Usuario carlos = usuario("Carlos Organizador", "organizador2@eventif.com", "org123", organizador);
        Usuario joao = usuario("João Participante", "participante@eventif.com", "part123", participante);
        Usuario ana = usuario("Ana Participante", "participante2@eventif.com", "part123", participante);

        if (eventoRepository.count() > 0) {
            return;
        }

        Categoria semana = categoriaRepository.save(new Categoria("Semana Acadêmica"));
        Categoria congresso = categoriaRepository.save(new Categoria("Congresso"));
        LocalDate hoje = LocalDate.now();

        // 1) Evento publicado, com vagas esgotadas e horários que se cruzam (demonstra RN05 e EX02)
        Evento semanaComputacao = evento("Semana de Computação do IFCE",
                "Palestras, minicursos e oficinas sobre desenvolvimento de software, dados e carreira em tecnologia.",
                "Auditório Central – IFCE Campus Fortaleza", hoje.plusDays(7), hoje.plusDays(9),
                StatusEvento.PUBLICADO, semana, maria);
        Atividade abertura = atividade(semanaComputacao, "Abertura: o mercado de software em 2027",
                TipoAtividade.PALESTRA, "Profa. Helena Costa", hoje.plusDays(7), 9, 11, 2, 80);
        Atividade spring = atividade(semanaComputacao, "Spring Boot do zero ao deploy",
                TipoAtividade.MINICURSO, "Prof. Corneli Furtado", hoje.plusDays(7), 14, 18, 4, 1);
        atividade(semanaComputacao, "Oficina de Git e GitHub",
                TipoAtividade.OFICINA, "Lucas Andrade", hoje.plusDays(7), 14, 16, 2, 20);
        atividade(semanaComputacao, "Segurança em aplicações web",
                TipoAtividade.PALESTRA, "Dra. Renata Lima", hoje.plusDays(8), 10, 12, 2, 60);
        atividade(semanaComputacao, "Docker na prática",
                TipoAtividade.MINICURSO, "Bruno Teixeira", hoje.plusDays(9), 8, 12, 4, 25);
        eventoRepository.save(semanaComputacao);

        // 2) Evento publicado de outro organizador (demonstra o 403 ao trocar o id na URL)
        Evento congressoInovacao = evento("Congresso de Inovação e Tecnologia",
                "Dois dias de trabalhos científicos, painéis e oficinas com pesquisadores da região.",
                "Centro de Eventos do Ceará", hoje.plusDays(20), hoje.plusDays(21),
                StatusEvento.PUBLICADO, congresso, carlos);
        atividade(congressoInovacao, "Inteligência artificial aplicada à educação",
                TipoAtividade.PALESTRA, "Dr. Paulo Mendes", hoje.plusDays(20), 9, 11, 2, 100);
        atividade(congressoInovacao, "Escrita de artigos científicos",
                TipoAtividade.OFICINA, "Profa. Clara Nunes", hoje.plusDays(21), 14, 17, 3, 30);
        eventoRepository.save(congressoInovacao);

        // 3) Evento encerrado com presença registrada (demonstra o certificado)
        Evento jornada = evento("Jornada de Engenharia de Software",
                "Encontro sobre qualidade, testes e arquitetura de software.",
                "Bloco de Telemática – IFCE", hoje.minusDays(10), hoje.minusDays(9),
                StatusEvento.ENCERRADO, semana, maria);
        Atividade testes = atividade(jornada, "Testes automatizados com JUnit 5",
                TipoAtividade.MINICURSO, "Prof. Daniel Rocha", hoje.minusDays(10), 8, 12, 4, 30);
        Atividade arquitetura = atividade(jornada, "Arquitetura em camadas",
                TipoAtividade.PALESTRA, "Profa. Sofia Martins", hoje.minusDays(9), 10, 12, 2, 50);
        eventoRepository.save(jornada);

        // 4) Rascunho (demonstra o fluxo de publicação)
        Evento workshop = evento("Workshop de Computação em Nuvem",
                "Laboratórios práticos de AWS e implantação de aplicações Java.",
                "Laboratório 3 – IFCE", hoje.plusDays(30), hoje.plusDays(30),
                StatusEvento.RASCUNHO, congresso, maria);
        atividade(workshop, "Primeiros passos na AWS",
                TipoAtividade.OFICINA, "Rafael Souza", hoje.plusDays(30), 9, 12, 3, 20);
        eventoRepository.save(workshop);

        inscricaoRepository.save(new Inscricao(joao, abertura));
        inscricaoRepository.save(new Inscricao(ana, spring));      // esgota a única vaga
        Inscricao presenteTestes = new Inscricao(joao, testes);
        presenteTestes.setPresente(true);
        inscricaoRepository.save(presenteTestes);
        Inscricao presenteArquitetura = new Inscricao(joao, arquitetura);
        presenteArquitetura.setPresente(true);
        inscricaoRepository.save(presenteArquitetura);
        inscricaoRepository.save(new Inscricao(ana, testes));      // ausente: sem certificado

        log.info("Dados de exemplo carregados: {} categorias, {} eventos.",
                categoriaRepository.count(), eventoRepository.count());
    }

    private Perfil perfil(String nome) {
        return perfilRepository.findByNome(nome).orElseGet(() -> perfilRepository.save(new Perfil(nome)));
    }

    private Usuario usuario(String nome, String email, String senha, Perfil perfil) {
        return usuarioRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            Usuario usuario = new Usuario(nome, email, passwordEncoder.encode(senha));
            usuario.adicionarPerfil(perfil);
            log.info("Usuário de exemplo criado: {} ({})", email, perfil.getNome());
            return usuarioRepository.save(usuario);
        });
    }

    private static Evento evento(String titulo, String descricao, String local, LocalDate inicio,
                                 LocalDate fim, StatusEvento status, Categoria categoria, Usuario organizador) {
        Evento evento = new Evento();
        evento.setTitulo(titulo);
        evento.setDescricao(descricao);
        evento.setLocal(local);
        evento.setDataInicio(inicio);
        evento.setDataFim(fim);
        evento.setStatus(status);
        evento.setCategoria(categoria);
        evento.setOrganizador(organizador);
        return evento;
    }

    private static Atividade atividade(Evento evento, String titulo, TipoAtividade tipo, String ministrante,
                                       LocalDate dia, int horaInicio, int horaFim, int cargaHoraria, int vagas) {
        Atividade atividade = new Atividade();
        atividade.setEvento(evento);
        atividade.setTitulo(titulo);
        atividade.setTipo(tipo);
        atividade.setMinistrante(ministrante);
        atividade.setInicio(LocalDateTime.of(dia, LocalTime.of(horaInicio, 0)));
        atividade.setFim(LocalDateTime.of(dia, LocalTime.of(horaFim, 0)));
        atividade.setCargaHoraria(cargaHoraria);
        atividade.setVagas(vagas);
        evento.getAtividades().add(atividade);
        return atividade;
    }
}
