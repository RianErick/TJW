package br.edu.ifce.eventif.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Email mais rigoroso que o {@code @Email} padrão, que aceita qualquer domínio
 * (inclusive "gmail.comn"). Este valida:
 * <ul>
 *   <li>o formato (usuario@dominio.tld);</li>
 *   <li>se o final do domínio existe na lista oficial da IANA (.com, .br, .edu ...);</li>
 *   <li>erros de digitação em provedores conhecidos, sugerindo a correção
 *       ("gmial.com" → "Você quis dizer ...@gmail.com?").</li>
 * </ul>
 */
@Documented
@Constraint(validatedBy = EmailValidoValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface EmailValido {

    String message() default "Email inválido";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
