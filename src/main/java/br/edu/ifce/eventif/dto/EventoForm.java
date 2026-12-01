package br.edu.ifce.eventif.dto;

import br.edu.ifce.eventif.domain.Evento;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Dados que o organizador pode editar. Usar um DTO evita que o formulário
 * altere campos como status ou organizador (mass assignment).
 */
public class EventoForm {

    @NotBlank(message = "Informe o título")
    @Size(max = 150, message = "Use no máximo 150 caracteres")
    private String titulo;

    @NotBlank(message = "Informe a descrição")
    @Size(max = 2000, message = "Use no máximo 2000 caracteres")
    private String descricao;

    @NotBlank(message = "Informe o local")
    @Size(max = 150, message = "Use no máximo 150 caracteres")
    private String local;

    @NotNull(message = "Informe a data de início")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dataInicio;

    @NotNull(message = "Informe a data de fim")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dataFim;

    @NotNull(message = "Escolha uma categoria")
    private Long categoriaId;

    public static EventoForm de(Evento evento) {
        EventoForm form = new EventoForm();
        form.titulo = evento.getTitulo();
        form.descricao = evento.getDescricao();
        form.local = evento.getLocal();
        form.dataInicio = evento.getDataInicio();
        form.dataFim = evento.getDataFim();
        form.categoriaId = evento.getCategoria().getId();
        return form;
    }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public String getLocal() { return local; }
    public void setLocal(String local) { this.local = local; }
    public LocalDate getDataInicio() { return dataInicio; }
    public void setDataInicio(LocalDate dataInicio) { this.dataInicio = dataInicio; }
    public LocalDate getDataFim() { return dataFim; }
    public void setDataFim(LocalDate dataFim) { this.dataFim = dataFim; }
    public Long getCategoriaId() { return categoriaId; }
    public void setCategoriaId(Long categoriaId) { this.categoriaId = categoriaId; }
}
