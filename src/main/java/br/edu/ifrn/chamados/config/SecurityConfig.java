package br.edu.ifrn.chamados.config;

import br.edu.ifrn.chamados.security.CustomUserDetailsService;
import br.edu.ifrn.chamados.security.JwtAuthenticationFilter;
import br.edu.ifrn.chamados.security.JwtService;
import br.edu.ifrn.chamados.security.RestSecurityHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    AuthenticationManager authenticationManager(CustomUserDetailsService usuarios, BCryptPasswordEncoder encoder) {
        var provider = new DaoAuthenticationProvider(usuarios);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwt,
                                            CustomUserDetailsService usuarios, RestSecurityHandler erros) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(handler -> handler.authenticationEntryPoint(erros).accessDeniedHandler(erros))
                .authorizeHttpRequests(acesso -> acesso
                        .requestMatchers(HttpMethod.POST, "/auth/login", "/auth/registrar").permitAll()
                        .requestMatchers(HttpMethod.POST, "/setores", "/categorias", "/usuarios").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/setores/*", "/categorias/*", "/usuarios/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/setores/*", "/categorias/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/usuarios/*/desativar").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/usuarios").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/chamados").hasRole("SOLICITANTE")
                        .requestMatchers(HttpMethod.PATCH, "/chamados/*/assumir", "/chamados/*/resolver").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.PATCH, "/chamados/*/cancelar").hasRole("SOLICITANTE")
                        .requestMatchers(HttpMethod.POST, "/chamados/*/interacoes").hasAnyRole("SOLICITANTE", "TECNICO")
                        .anyRequest().authenticated())
                .addFilterBefore(new JwtAuthenticationFilter(jwt, usuarios, erros), UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
