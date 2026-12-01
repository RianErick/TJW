package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.domain.Categoria;
import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final EventoRepository eventoRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, EventoRepository eventoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.eventoRepository = eventoRepository;
    }

    @Transactional(readOnly = true)
    public List<Categoria> listar() {
        return categoriaRepository.findAllByOrderByNomeAsc();
    }

    @Transactional(readOnly = true)
    public Categoria buscar(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria não encontrada."));
    }

    @Transactional
    public Categoria salvar(Categoria dados) {
        String nome = dados.getNome().trim();
        boolean duplicada = dados.getId() == null
                ? categoriaRepository.existsByNomeIgnoreCase(nome)
                : categoriaRepository.existsByNomeIgnoreCaseAndIdNot(nome, dados.getId());
        if (duplicada) {
            throw new RegraNegocioException("Já existe uma categoria chamada \"" + nome + "\".");
        }
        if (dados.getId() == null) {
            return categoriaRepository.save(new Categoria(nome));
        }
        Categoria existente = buscar(dados.getId());
        existente.setNome(nome);
        return existente;
    }

    @Transactional
    public void excluir(Long id) {
        Categoria categoria = buscar(id);
        if (eventoRepository.existsByCategoriaId(id)) {
            throw new RegraNegocioException("A categoria \"" + categoria.getNome()
                    + "\" tem eventos vinculados e não pode ser excluída.");
        }
        categoriaRepository.delete(categoria);
    }
}
