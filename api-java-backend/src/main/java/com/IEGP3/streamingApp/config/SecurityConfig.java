package com.IEGP3.streamingApp.config;

import com.IEGP3.streamingApp.repository.UserRepository;
import com.IEGP3.streamingApp.service.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import org.springframework.context.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.*;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

@Configuration
public class SecurityConfig {
  @Bean
  PasswordEncoder passwords() {
    return new BCryptPasswordEncoder();
  }

  private void reject(HttpServletResponse res, int status) throws IOException {
    res.setStatus(status);
    res.setContentType("application/json;charset=UTF-8");
    if (status == 401) res.setHeader("WWW-Authenticate", "Bearer");
    res.getWriter()
        .write(
            status == 401
                ? "{\"error\":\"UNAUTHORIZED\",\"message\":\"Entre novamente.\"}"
                : "{\"error\":\"FORBIDDEN\",\"message\":\"Acesso negado.\"}");
  }

  @Bean
  @Order(1)
  SecurityFilterChain api(HttpSecurity http) throws Exception {
    return http.securityMatcher("/api/**")
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .csrf(csrf -> csrf.disable())
        .authorizeHttpRequests(
            a ->
                a.requestMatchers(HttpMethod.POST, "/api/v1/auth/*")
                    .permitAll()
                    .requestMatchers("/api/v1/admin/**")
                    .hasRole("ADMIN")
                    .anyRequest()
                    .hasAnyRole("USER", "ADMIN"))
        .oauth2ResourceServer(
            o ->
                o.jwt(
                        j ->
                            j.jwtAuthenticationConverter(
                                token ->
                                    new JwtAuthenticationToken(
                                        token,
                                        List.of(
                                            new SimpleGrantedAuthority(
                                                "ROLE_" + token.getClaimAsString("role"))))))
                    .bearerTokenResolver(
                        request ->
                            request.getRequestURI().startsWith("/api/v1/auth/")
                                ? null
                                : new org.springframework.security.oauth2.server.resource.web
                                        .DefaultBearerTokenResolver()
                                    .resolve(request))
                    .authenticationEntryPoint((req, res, e) -> reject(res, 401))
                    .accessDeniedHandler((req, res, e) -> reject(res, 403)))
        .exceptionHandling(
            e ->
                e.authenticationEntryPoint((req, res, ex) -> reject(res, 401))
                    .accessDeniedHandler((req, res, ex) -> reject(res, 403)))
        .build();
  }

  public record Listener(long id, int version)
      implements java.io.Serializable, java.security.Principal {
    public String getName() {
      return Long.toString(id);
    }
  }

  @Bean
  SecurityFilterChain web(HttpSecurity http, AccountService accounts, UserRepository users)
      throws Exception {
    return http.headers(h -> h.referrerPolicy(r -> r.policy(ReferrerPolicy.NO_REFERRER)))
        .authorizeHttpRequests(
            a ->
                a.requestMatchers(
                        "/",
                        "/login",
                        "/cadastro",
                        "/confirmar-email",
                        "/codigo",
                        "/codigo/novo",
                        "/recuperar",
                        "/redefinir-senha",
                        "/css/**",
                        "/fonts/**",
                        "/art/**",
                        "/js/**",
                        "/actuator/health",
                        "/error")
                    .permitAll()
                    .requestMatchers("/catalogo", "/social/**", "/preview/**")
                    .authenticated()
                    .anyRequest()
                    .denyAll())
        .authenticationManager(
            input -> {
              try {
                var details = (WebAuthenticationDetails) input.getDetails();
                var user =
                    accounts.authenticate(
                        input.getName(),
                        (String) input.getCredentials(),
                        details.getRemoteAddress());
                return UsernamePasswordAuthenticationToken.authenticated(
                    new Listener(user.getId(), user.getSessionVersion()),
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().getName())));
              } catch (Problem problem) {
                throw new BadCredentialsException("Login recusado");
              }
            })
        .formLogin(
            f ->
                f.loginPage("/login")
                    .defaultSuccessUrl("/catalogo", true)
                    .failureUrl("/login?erro")
                    .permitAll())
        .logout(l -> l.logoutSuccessUrl("/login?saiu"))
        .addFilterBefore(
            (request, response, chain) -> {
              var req = (HttpServletRequest) request;
              var auth =
                  org.springframework.security.core.context.SecurityContextHolder.getContext()
                      .getAuthentication();
              if (auth != null
                  && auth.getPrincipal() instanceof Listener user
                  && !users.existsByIdAndSessionVersion(user.id(), user.version())) {
                if (req.getSession(false) != null) req.getSession().invalidate();
                org.springframework.security.core.context.SecurityContextHolder.clearContext();
                ((HttpServletResponse) response).sendRedirect("/login?expirou");
                return;
              }
              chain.doFilter(request, response);
            },
            AuthorizationFilter.class)
        .build();
  }
}
