package cl.duoc.pequegest.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Login con dos roles:
 *  - DIRECTORA: acceso total (matrícula, pagos, proceso mensual, auditoría).
 *  - EDUCADORA: ve niños, registra asistencia y maneja las fichas (MongoDB).
 * La web usa formulario de login; la API REST (/api/**) acepta HTTP Basic.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/css/**", "/login", "/error").permitAll()
                // Solo la directora: cobranza, procesos PL/SQL y auditoría
                .requestMatchers("/pagos/**", "/procesos/**", "/auditoria/**").hasRole("DIRECTORA")
                .requestMatchers("/api/pagos/**", "/api/procesos/**").hasRole("DIRECTORA")
                // Matricular, retirar o mover niños: solo la directora
                .requestMatchers(HttpMethod.POST, "/ninos", "/ninos/**").hasRole("DIRECTORA")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/", true)
                .permitAll())
            .logout(logout -> logout
                .logoutSuccessUrl("/login?salir")
                .permitAll())
            .httpBasic(Customizer.withDefaults())
            .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
            .exceptionHandling(ex -> ex.accessDeniedPage("/acceso-denegado"));
        return http.build();
    }

    @Bean
    public UserDetailsService usuarios(PasswordEncoder encoder) {
        return new InMemoryUserDetailsManager(
            User.withUsername("directora")
                .password(encoder.encode("directora123"))
                .roles("DIRECTORA")
                .build(),
            User.withUsername("educadora")
                .password(encoder.encode("educadora123"))
                .roles("EDUCADORA")
                .build()
        );
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
