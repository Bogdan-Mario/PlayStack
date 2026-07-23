package com.team4.api.config;

import com.team4.api.security.JwtAuthenticationFilter;
import com.team4.api.security.RestAccessDeniedHandler;
import com.team4.api.security.RestAuthenticationEntryPoint;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity // Adăugat: Activează regulile custom de securitate complet
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter,
                          RestAuthenticationEntryPoint authenticationEntryPoint,
                          RestAccessDeniedHandler accessDeniedHandler) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // Activăm CORS-ul cu setările default pentru a permite request-urile preflight (OPTIONS)
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth -> auth
                        // Adaugă obligatoriu "/error" în lista de permitAll()
                        .requestMatchers("/health/**", "/auth/**", "/v1/auth/**", "/error").permitAll()

                        // Crearea de jocuri e un drept de DEVELOPER (fost ADMIN).
                        .requestMatchers(HttpMethod.POST, "/games").hasRole("DEVELOPER")
                        // Crearea de iteme e o operatiune de administrare platforma (ADMIN).
                        .requestMatchers(HttpMethod.POST, "/items").hasRole("ADMIN")
                        // Administrare cont (ADMIN): schimbarea rolului si stergerea contului.
                        // Trebuie inaintea matcher-ului general /players/** (primul match castiga).
                        .requestMatchers(HttpMethod.PATCH, "/players/*/role").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/players/*").hasRole("ADMIN")
                        .requestMatchers("/gifts/**", "/games/**", "/leaderboard/**", "/players/**").authenticated()
                        .anyRequest().authenticated()
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))

                // Aplicăm filtrul JWT
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}