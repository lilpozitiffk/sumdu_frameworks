package sumdu.edu.ua.web.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.authentication.ExceptionMappingAuthenticationFailureHandler;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.util.matcher.AnyRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

import java.util.Map;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    static final RequestMatcher API = new OrRequestMatcher(
            SecurityConfig::isApiPath,
            request -> isJson(request.getContentType()) || isJson(request.getHeader("Accept")));

    static final RequestMatcher NO_CSRF = new OrRequestMatcher(
            SecurityConfig::isApiPath,
            request -> isJson(request.getContentType()));

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/register", "/confirm", "/403", "/error").permitAll()
                .requestMatchers("/style.css", "/css/**", "/js/**", "/images/**", "/favicon.ico").permitAll()
                .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                .requestMatchers("/actuator/**").hasRole("ADMIN")
                .requestMatchers("/books/add", "/books/*/edit", "/books/*/delete").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/books").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/comments/delete").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/books/*/comments", "/comments").hasAnyRole("USER", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/**", "/books/**", "/users/**", "/").hasAnyRole("USER", "ADMIN")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/books")
                .failureHandler(loginFailure())
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .permitAll())
            .httpBasic(Customizer.withDefaults())
            .exceptionHandling(ex -> ex
                .defaultAuthenticationEntryPointFor(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED), API)
                .defaultAccessDeniedHandlerFor(new AccessDeniedHandlerImpl(), API)
                .defaultAccessDeniedHandlerFor(pageDenied(), AnyRequestMatcher.INSTANCE))
            .csrf(csrf -> csrf.ignoringRequestMatchers(NO_CSRF));
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private static ExceptionMappingAuthenticationFailureHandler loginFailure() {
        ExceptionMappingAuthenticationFailureHandler handler = new ExceptionMappingAuthenticationFailureHandler();
        handler.setDefaultFailureUrl("/login?error");
        handler.setExceptionMappings(Map.of(DisabledException.class.getName(), "/login?unconfirmed"));
        return handler;
    }

    private static AccessDeniedHandlerImpl pageDenied() {
        AccessDeniedHandlerImpl handler = new AccessDeniedHandlerImpl();
        handler.setErrorPage("/403");
        return handler;
    }

    private static boolean isApiPath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri.startsWith(request.getContextPath() + "/api/") || uri.startsWith(request.getContextPath() + "/actuator/");
    }

    private static boolean isJson(String header) {
        if (header == null || header.isBlank()) {
            return false;
        }
        try {
            return MediaType.parseMediaTypes(header).stream()
                    .anyMatch(type -> !type.isWildcardType() && type.isCompatibleWith(MediaType.APPLICATION_JSON));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
