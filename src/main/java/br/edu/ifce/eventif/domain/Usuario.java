package br.edu.ifce.eventif.domain;

import jakarta.persistence.*;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "usuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    /** RN01: email único também garantido no banco. */
    @Column(nullable = false, unique = true, length = 150)
    private String email;

    /** Hash BCrypt, nunca a senha pura. */
    @Column(nullable = false, length = 100)
    private String senha;

    @Column(nullable = false)
    private boolean ativo = true;

    /**
     * Lado dono do @ManyToMany (tem a tabela de junção usuario_perfil).
     * EAGER porque os perfis são lidos em todo login para montar as authorities.
     */
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "usuario_perfil",
            joinColumns = @JoinColumn(name = "usuario_id"),
            inverseJoinColumns = @JoinColumn(name = "perfil_id"))
    private Set<Perfil> perfis = new HashSet<>();

    protected Usuario() {
    }

    public Usuario(String nome, String email, String senha) {
        this.nome = nome;
        this.email = email;
        this.senha = senha;
    }

    public boolean temPerfil(String nomePerfil) {
        return perfis.stream().anyMatch(p -> p.getNome().equals(nomePerfil));
    }

    public void adicionarPerfil(Perfil perfil) {
        perfis.add(perfil);
        perfil.getUsuarios().add(this);
    }

    public void removerPerfil(Perfil perfil) {
        perfis.remove(perfil);
        perfil.getUsuarios().remove(this);
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getSenha() { return senha; }
    public void setSenha(String senha) { this.senha = senha; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
    public Set<Perfil> getPerfis() { return perfis; }
}
