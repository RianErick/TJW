package br.edu.ifce.eventif.domain;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * RN04 também no banco: a restrição única impede duas inscrições
 * do mesmo usuário na mesma atividade.
 */
@Entity
@Table(name = "inscricao",
        uniqueConstraints = @UniqueConstraint(name = "uk_inscricao_usuario_atividade",
                columnNames = {"usuario_id", "atividade_id"}))
public class Inscricao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime dataHora;

    @Column(nullable = false)
    private boolean presente = false;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean naListaDeEspera = false;

    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @ManyToOne(optional = false)
    @JoinColumn(name = "atividade_id")
    private Atividade atividade;

    protected Inscricao() {
    }

    public Inscricao(Usuario usuario, Atividade atividade) {
        this.usuario = usuario;
        this.atividade = atividade;
        this.dataHora = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public LocalDateTime getDataHora() { return dataHora; }
    public boolean isPresente() { return presente; }
    public boolean isNaListaDeEspera() { return naListaDeEspera; }
    public void setNaListaDeEspera(boolean naListaDeEspera) { this.naListaDeEspera = naListaDeEspera; }
    public void setPresente(boolean presente) { this.presente = presente; }
    public Usuario getUsuario() { return usuario; }
    public Atividade getAtividade() { return atividade; }
}
