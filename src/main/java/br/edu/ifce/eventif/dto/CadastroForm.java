package br.edu.ifce.eventif.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Formulário de cadastro público (RF01). */
public class CadastroForm {

    @NotBlank(message = "Informe seu nome")
    @Size(max = 120, message = "Use no máximo 120 caracteres")
    private String nome;

    @NotBlank(message = "Informe seu email")
    @Email(message = "Email inválido")
    @Size(max = 150, message = "Use no máximo 150 caracteres")
    private String email;

    @NotBlank(message = "Informe uma senha")
    @Size(min = 6, max = 60, message = "A senha deve ter entre 6 e 60 caracteres")
    private String senha;

    @NotBlank(message = "Confirme a senha")
    private String confirmacaoSenha;

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getSenha() { return senha; }
    public void setSenha(String senha) { this.senha = senha; }
    public String getConfirmacaoSenha() { return confirmacaoSenha; }
    public void setConfirmacaoSenha(String confirmacaoSenha) { this.confirmacaoSenha = confirmacaoSenha; }
}
