package br.edu.ifce.eventif.domain;

import jakarta.persistence.*;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Perfil de acesso. O nome já segue o padrão do Spring Security (ROLE_*),
 * então vira GrantedAuthority sem conversão.
 */
@Entity
@Table(name = "perfil")
public class Perfil {

    public static final String PARTICIPANTE = "ROLE_PARTICIPANTE";
    public static final String ORGANIZADOR = "ROLE_ORGANIZADOR";
    public static final String ADMIN = "ROLE_ADMIN";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String nome;

    /** Lado inverso do relacionamento; o dono é Usuario.perfis. */
    @ManyToMany(mappedBy = "perfis")
    private Set<Usuario> usuarios = new HashSet<>();

    protected Perfil() {
    }

    public Perfil(String nome) {
        this.nome = nome;
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public Set<Usuario> getUsuarios() { return usuarios; }

    /** Nome sem o prefixo ROLE_, para exibição. */
    public String getRotulo() {
        return nome.replace("ROLE_", "");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Perfil outro)) return false;
        return Objects.equals(nome, outro.nome);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(nome);
    }
}
