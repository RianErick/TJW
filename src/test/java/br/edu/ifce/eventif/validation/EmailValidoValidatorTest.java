package br.edu.ifce.eventif.validation;

import br.edu.ifce.eventif.dto.CadastroForm;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class EmailValidoValidatorTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private Set<String> errosDe(String campo, CadastroForm form) {
        return validator.validate(form).stream()
                .filter(v -> v.getPropertyPath().toString().equals(campo))
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.toSet());
    }

    private CadastroForm form(String nome, String email, String senha) {
        CadastroForm form = new CadastroForm();
        form.setNome(nome);
        form.setEmail(email);
        form.setSenha(senha);
        form.setConfirmacaoSenha(senha);
        return form;
    }

    @ParameterizedTest(name = "{0} → sugere {1}")
    @CsvSource({
            "rian.eric@gmail.comn, rian.eric@gmail.com",
            "rian.eric@gmial.com, rian.eric@gmail.com",
            "rian.eric@gmail.con, rian.eric@gmail.com",
            "rian.eric@hotmal.com, rian.eric@hotmail.com",
            "rian.eric@outlok.com, rian.eric@outlook.com",
            "rian.eric@yahoo.com.bt, rian.eric@yahoo.com.br"
    })
    @DisplayName("Erro de digitação em provedor conhecido recebe sugestão")
    void sugereCorrecao(String digitado, String sugerido) {
        assertThat(errosDe("email", form("Rian Erick", digitado, "senha123")))
                .singleElement().asString().contains("Você quis dizer " + sugerido + "?");
    }

    @ParameterizedTest
    @ValueSource(strings = {"aluno@empresa.comn", "aluno@faculdade.xyzw123", "aluno@ifce.edu.brr"})
    @DisplayName("Domínio com final inexistente é recusado")
    void recusaTldInexistente(String email) {
        assertThat(errosDe("email", form("Rian Erick", email, "senha123")))
                .singleElement().asString().contains("não existe");
    }

    @ParameterizedTest
    @ValueSource(strings = {"aluno@", "@gmail.com", "aluno", "aluno@@gmail.com", "alu no@gmail.com"})
    @DisplayName("Formato inválido é recusado")
    void recusaFormato(String email) {
        assertThat(errosDe("email", form("Rian Erick", email, "senha123"))).isNotEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"rian.eric@gmail.com", "Rian.Eric@Gmail.com", "joao@aluno.ifce.edu.br",
            "maria@ifsc.edu.br", "contato@fastmind.com.br", "ana+eventos@outlook.com", "pedro@mail.com",
            "lucas@ymail.com"})
    @DisplayName("Emails corretos (inclusive domínios parecidos com provedores) são aceitos")
    void aceitaValidos(String email) {
        assertThat(errosDe("email", form("Rian Erick", email, "senha123"))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Rian", "Rian 123", "R1an Erick", "  ", "Rian_Erick"})
    @DisplayName("Nome precisa de nome e sobrenome só com letras")
    void recusaNomeIncompleto(String nome) {
        assertThat(errosDe("nome", form(nome, "rian@gmail.com", "senha123"))).isNotEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Rian Erick", "João da Silva", "Ana-Clara D'Ávila", "Maria J. Souza"})
    @DisplayName("Nomes compostos e acentuados são aceitos")
    void aceitaNomes(String nome) {
        assertThat(errosDe("nome", form(nome, "rian@gmail.com", "senha123"))).isEmpty();
    }

    @Test
    @DisplayName("Senha precisa ter letra e número")
    void senhaComLetraENumero() {
        assertThat(errosDe("senha", form("Rian Erick", "rian@gmail.com", "abcdefg"))).isNotEmpty();
        assertThat(errosDe("senha", form("Rian Erick", "rian@gmail.com", "1234567"))).isNotEmpty();
        assertThat(errosDe("senha", form("Rian Erick", "rian@gmail.com", "senha123"))).isEmpty();
    }
}
