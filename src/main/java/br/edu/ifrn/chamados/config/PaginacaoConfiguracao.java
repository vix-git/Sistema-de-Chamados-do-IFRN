package br.edu.ifrn.chamados.config;

import br.edu.ifrn.chamados.exception.ParametroInvalidoException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.config.PageableHandlerMethodArgumentResolverCustomizer;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;
import java.util.Set;

@Configuration
public class PaginacaoConfiguracao implements WebMvcConfigurer {

    @Bean
    PageableHandlerMethodArgumentResolverCustomizer personalizarPaginacao() {
        return resolver -> {
            resolver.setMaxPageSize(50);
            resolver.setFallbackPageable(PageRequest.of(0, 10));
        };
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                if (handler instanceof HandlerMethod metodo && Arrays.stream(metodo.getMethodParameters())
                        .anyMatch(parametro -> parametro.getParameterType() == Pageable.class)) {
                    validarNumero(request, "page", 0);
                    validarNumero(request, "size", 1);
                }
                return true;
            }
        });
    }

    public static void validarOrdenacao(Pageable pageable, String... campos) {
        Set<String> permitidos = Set.of(campos);
        if (pageable.getSort().stream().anyMatch(ordem -> !permitidos.contains(ordem.getProperty()))) {
            throw new ParametroInvalidoException("Campo de ordenação inválido.");
        }
    }

    private static void validarNumero(HttpServletRequest request, String campo, int minimo) {
        String valor = request.getParameter(campo);
        if (valor == null) {
            return;
        }
        try {
            if (Integer.parseInt(valor) >= minimo) {
                return;
            }
        } catch (NumberFormatException ignored) {
            // O Spring Data usaria o valor padrão para entradas inválidas.
        }
        throw new ParametroInvalidoException("Valor inválido para o parâmetro " + campo + ".");
    }
}
