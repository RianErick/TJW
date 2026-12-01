package br.edu.ifce.eventif.dto;

import br.edu.ifce.eventif.domain.Atividade;
import br.edu.ifce.eventif.domain.TipoAtividade;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

public class AtividadeForm {

    public static final String FORMATO_DATA_HORA = "yyyy-MM-dd'T'HH:mm";

    @NotBlank(message = "Informe o título")
    @Size(max = 150, message = "Use no máximo 150 caracteres")
    private String titulo;

    @NotNull(message = "Escolha o tipo")
    private TipoAtividade tipo;

    @NotBlank(message = "Informe o ministrante")
    @Size(max = 120, message = "Use no máximo 120 caracteres")
    private String ministrante;

    @NotNull(message = "Informe o início")
    @DateTimeFormat(pattern = FORMATO_DATA_HORA)
    private LocalDateTime inicio;

    @NotNull(message = "Informe o fim")
    @DateTimeFormat(pattern = FORMATO_DATA_HORA)
    private LocalDateTime fim;

    @NotNull(message = "Informe a carga horária")
    @Positive(message = "A carga horária deve ser maior que zero")
    @Max(value = 200, message = "A carga horária deve ser de no máximo 200 horas")
    private Integer cargaHoraria;

    @NotNull(message = "Informe o número de vagas")
    @Positive(message = "O número de vagas deve ser maior que zero")
    @Max(value = 5000, message = "O número de vagas deve ser de no máximo 5000")
    private Integer vagas;

    public static AtividadeForm de(Atividade atividade) {
        AtividadeForm form = new AtividadeForm();
        form.titulo = atividade.getTitulo();
        form.tipo = atividade.getTipo();
        form.ministrante = atividade.getMinistrante();
        form.inicio = atividade.getInicio();
        form.fim = atividade.getFim();
        form.cargaHoraria = atividade.getCargaHoraria();
        form.vagas = atividade.getVagas();
        return form;
    }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public TipoAtividade getTipo() { return tipo; }
    public void setTipo(TipoAtividade tipo) { this.tipo = tipo; }
    public String getMinistrante() { return ministrante; }
    public void setMinistrante(String ministrante) { this.ministrante = ministrante; }
    public LocalDateTime getInicio() { return inicio; }
    public void setInicio(LocalDateTime inicio) { this.inicio = inicio; }
    public LocalDateTime getFim() { return fim; }
    public void setFim(LocalDateTime fim) { this.fim = fim; }
    public Integer getCargaHoraria() { return cargaHoraria; }
    public void setCargaHoraria(Integer cargaHoraria) { this.cargaHoraria = cargaHoraria; }
    public Integer getVagas() { return vagas; }
    public void setVagas(Integer vagas) { this.vagas = vagas; }
}
