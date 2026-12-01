package br.edu.ifce.eventif.dto;

import br.edu.ifce.eventif.validation.EmailValido;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Formulário de cadastro público (RF01). */
public class CadastroForm {

    /** O nome vai impresso no certificado, por isso exige nome e sobrenome, só com letras. */
    @NotBlank(message = "Informe seu nome")
    @Size(max = 120, message = "Use no máximo 120 caracteres")
    @Pattern(regexp = "^\\s*\\p{L}+(?:['.-]?\\p{L}+)*\\.?(?:\\s+\\p{L}+(?:['.-]?\\p{L}+)*\\.?)+\\s*$",
            message = "Informe nome e sobrenome, só com letras (é o nome que sai no certificado)")
    private String nome;

    @NotBlank(message = "Informe seu email")
    @EmailValido
    @Size(max = 150, message = "Use no máximo 150 caracteres")
    private String email;

    @NotBlank(message = "Informe uma senha")
    @Size(min = 6, max = 60, message = "A senha deve ter entre 6 e 60 caracteres")
    @Pattern(regexp = "^(?=.*\\p{L})(?=.*\\d).*$", message = "A senha precisa ter ao menos uma letra e um número")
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
