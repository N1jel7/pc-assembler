package by.bsu.n1jel.pc.assembler.config;

import by.bsu.n1jel.pc.assembler.repository.AppUserRepository;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
@EnableMethodSecurity
public class SecurityConfiguration {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    HttpSessionEventPublisher sessionEvents() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    UserDetailsService userDetailsService(AppUserRepository users) {
        return email -> users.findByEmail(email.trim().toLowerCase(java.util.Locale.ROOT))
                .map(u -> User.withUsername(u.getEmail()).password(u.getPasswordHash())
                        .roles(u.getRole().name()).disabled(!u.isEnabled()).build())
                .orElseThrow(() -> new UsernameNotFoundException("Неверный email или пароль"));
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, SessionRegistry sessions) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/assets/**", "/favicon.ico", "/error", "/login", "/register").permitAll()
                        .requestMatchers("/admin/**", "/producers/**", "/specification-types/**",
                                "/api/v1/producers/**", "/api/v1/specifications/**", "/swagger-ui/**", "/v3/api-docs/**").hasRole("ADMIN")
                        .requestMatchers("/account/**", "/components/select", "/builds/create", "/builds/*/edit", "/api/v1/configurator/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/v1/components/search/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/", "/components", "/components/{id:[0-9]+}",
                                "/builds", "/builds/{id:[0-9]+}", "/images/**",
                                "/api/v1/components", "/api/v1/components/{id:[0-9]+}", "/api/v1/components/types",
                        "/api/v1/components/type/{id:[0-9]+}", "/api/v1/components/types/{id:[0-9]+}",
                        "/api/v1/builds/**", "/api/v1/images/{id:[0-9]+}").permitAll()
                        .requestMatchers("/builds/**", "/api/v1/builds/**", "/api/v1/images/**").authenticated()
                        .anyRequest().hasRole("ADMIN"))
                .formLogin(form -> form.loginPage("/login").usernameParameter("email")
                        .defaultSuccessUrl("/account", true).failureUrl("/login?error").permitAll())
                .logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true).deleteCookies("JSESSIONID"))
                .sessionManagement(session -> session.sessionFixation(fixation -> fixation.changeSessionId())
                    .maximumSessions(-1).sessionRegistry(sessions).expiredUrl("/login?expired"))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((req, res, ex) -> {
                            if (req.getRequestURI().startsWith("/api/")) res.sendError(401);
                            else new LoginUrlAuthenticationEntryPoint("/login").commence(req, res, ex);
                        })
                        .accessDeniedHandler((req, res, ex) -> res.sendError(403, "Недостаточно прав")));
        return http.build();
    }
}
