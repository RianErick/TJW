package br.edu.ifce.eventif.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.apache.commons.validator.routines.DomainValidator;
import org.apache.commons.validator.routines.EmailValidator;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public class EmailValidoValidator implements ConstraintValidator<EmailValido, String> {

    /**
     * Provedores pessoais mais usados; base para detectar erro de digitação.
     * Domínios institucionais (.edu.br) ficam de fora de propósito: "ifsc.edu.br" e "ifc.edu.br"
     * são reais e estão a 1-2 letras de "ifce.edu.br".
     */
    static final List<String> DOMINIOS_CONHECIDOS = List.of(
            "gmail.com", "hotmail.com", "hotmail.com.br", "outlook.com", "outlook.com.br", "live.com",
            "yahoo.com", "yahoo.com.br", "icloud.com", "uol.com.br", "bol.com.br", "terra.com.br",
            "protonmail.com");

    /** Domínios reais parecidos com os de cima, que não devem receber sugestão. */
    static final Set<String> DOMINIOS_LEGITIMOS = Set.of(
            "mail.com", "email.com", "ymail.com", "gmx.com", "aol.com", "msn.com", "live.com.br",
            "zoho.com", "proton.me", "me.com", "mac.com", "globo.com", "ig.com.br", "r7.com");

    private static final EmailValidator FORMATO = EmailValidator.getInstance(false, true);
    private static final DomainValidator DOMINIO = DomainValidator.getInstance(false);

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext context) {
        if (valor == null || valor.isBlank()) {
            return true; // campo vazio é responsabilidade do @NotBlank
        }
        String email = valor.trim().toLowerCase();
        int arroba = email.lastIndexOf('@');
        if (arroba <= 0 || arroba == email.length() - 1 || email.indexOf('@') != arroba) {
            return falhar(context, "Informe um email no formato nome@dominio.com");
        }
        String usuario = email.substring(0, arroba);
        String dominio = email.substring(arroba + 1);

        Optional<String> sugestao = sugerirDominio(dominio);
        if (sugestao.isPresent()) {
            return falhar(context, "Parece haver um erro de digitação no domínio. Você quis dizer "
                    + usuario + "@" + sugestao.get() + "?");
        }
        if (!DOMINIO.isValid(dominio)) {
            String tld = dominio.contains(".") ? dominio.substring(dominio.lastIndexOf('.')) : dominio;
            return falhar(context, "O domínio \"" + dominio + "\" não existe (\"" + tld
                    + "\" não é um final de domínio válido). Confira o que vem depois do @.");
        }
        if (!FORMATO.isValid(email)) {
            return falhar(context, "Email inválido. Use apenas letras, números e . _ - + antes do @");
        }
        return true;
    }

    /**
     * Se o domínio digitado não é um provedor conhecido, mas está a no máximo 2 letras
     * de distância de um (ex.: "gmail.comn", "gmial.com", "hotmal.com"), devolve o provedor certo.
     */
    static Optional<String> sugerirDominio(String dominio) {
        if (DOMINIOS_CONHECIDOS.contains(dominio) || DOMINIOS_LEGITIMOS.contains(dominio)) {
            return Optional.empty();
        }
        String melhor = null;
        int menorDistancia = Integer.MAX_VALUE;
        for (String conhecido : DOMINIOS_CONHECIDOS) {
            int distancia = distancia(dominio, conhecido);
            if (distancia < menorDistancia) {
                menorDistancia = distancia;
                melhor = conhecido;
            }
        }
        return menorDistancia <= 2 ? Optional.of(melhor) : Optional.empty();
    }

    /** Distância de Levenshtein: quantas letras inserir, remover ou trocar para ir de a até b. */
    static int distancia(String a, String b) {
        int[] anterior = new int[b.length() + 1];
        int[] atual = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            anterior[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            atual[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int custo = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                atual[j] = Math.min(Math.min(atual[j - 1] + 1, anterior[j] + 1), anterior[j - 1] + custo);
            }
            int[] troca = anterior;
            anterior = atual;
            atual = troca;
        }
        return anterior[b.length()];
    }

    private static boolean falhar(ConstraintValidatorContext context, String mensagem) {
        context.disableDefaultConstraintViolation();
        // escapa caracteres especiais de template, pois a mensagem contém o texto digitado
        String segura = mensagem.replace("\\", "\\\\").replace("{", "\\{").replace("}", "\\}").replace("$", "\\$");
        context.buildConstraintViolationWithTemplate(segura).addConstraintViolation();
        return false;
    }
}
