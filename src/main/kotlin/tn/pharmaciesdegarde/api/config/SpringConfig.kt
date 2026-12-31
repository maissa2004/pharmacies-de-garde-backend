package tn.pharmaciesdegarde.api.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpStatus
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.HttpStatusEntryPoint
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.http.HttpMethod
@Configuration
class SecurityConfig(private val jwtAuthFilter: JwtAuthFilter) {

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .exceptionHandling { it.authenticationEntryPoint(HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)) }
            .authorizeHttpRequests { auth ->
                auth.requestMatchers(
                    "/api/auth/login",
                    "/api/auth/register",
                    "/api/auth/register-pharmacien",
                    "/api/auth/upload-justificatif"
                ).permitAll()
                auth.requestMatchers(HttpMethod.PUT, "/api/auth/me").authenticated()
                auth.requestMatchers("/api/admin/**").hasRole("ADMIN")
                auth.requestMatchers("/api/pharmacien/**").hasRole("PHARMACIEN")
                auth.requestMatchers(HttpMethod.POST, "/api/pharmacies/*/signalements").authenticated()
                auth.requestMatchers(HttpMethod.POST, "/api/pharmacies/*/erreurs").authenticated()
                auth.requestMatchers(HttpMethod.POST, "/api/medicaments/*/pharmacies/*/signalements").authenticated()
                auth.requestMatchers("/api/favoris/**").authenticated()
                auth.requestMatchers("/api/alertes/**", "/api/notifications/**").authenticated()
                auth.requestMatchers(HttpMethod.GET, "/api/pharmacies/**", "/api/gardes/**", "/api/medicaments/**").permitAll()
                auth.anyRequest().authenticated()
            }
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter::class.java)
        return http.build()
    }
}