package br.edu.ifce.eventif.config;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.support.RequestContextUtils;

import java.io.IOException;

/**
 * Rede de segurança para as ações (publicar, inscrever, cancelar...):
 * uma RegraNegocioException volta para a página anterior com a mensagem
 * em um flash attribute (RI03), sem regra de negócio no controller.
 */
@ControllerAdvice
public class ErrosAdvice {

    @ExceptionHandler(RegraNegocioException.class)
    public void regraNegocio(RegraNegocioException ex, HttpServletRequest request,
                             HttpServletResponse response) throws IOException {
        FlashMap flash = RequestContextUtils.getOutputFlashMap(request);
        flash.put("erro", ex.getMessage());
        RequestContextUtils.saveOutputFlashMap(voltarPara(request), request, response);
        response.sendRedirect(voltarPara(request));
    }

    private static String voltarPara(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer != null && referer.startsWith(request.getScheme() + "://" + request.getHeader("Host"))) {
            return referer;
        }
        return request.getContextPath() + "/";
    }
}
