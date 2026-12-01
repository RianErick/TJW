package br.edu.ifce.eventif.domain;

public enum TipoAtividade {
    PALESTRA("Palestra"),
    MINICURSO("Minicurso"),
    OFICINA("Oficina");

    private final String descricao;

    TipoAtividade(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
