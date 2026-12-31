package tn.pharmaciesdegarde.api.config

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import tn.pharmaciesdegarde.api.entity.Role
import tn.pharmaciesdegarde.api.entity.StatutCompte
import tn.pharmaciesdegarde.api.repository.UtilisateurRepository

@Component
class JwtAuthFilter(
    private val jwtService: JwtService,
    private val utilisateurRepository: UtilisateurRepository
) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val header = request.getHeader("Authorization")
        if (header != null && header.startsWith("Bearer ")) {
            val claims = jwtService.parse(header.removePrefix("Bearer "))
            if (claims != null) {
                val email = claims.subject
                val roleClaim = claims["role"] as? String
                if (!email.isNullOrBlank() && !roleClaim.isNullOrBlank()) {
                    val user = utilisateurRepository.findByEmail(email)
                    val isAccountValid = user != null &&
                        (user.role != Role.PHARMACIEN || user.statut == StatutCompte.VALIDE)
                    if (isAccountValid) {
                        SecurityContextHolder.getContext().authentication =
                            UsernamePasswordAuthenticationToken(
                                user.email, null, listOf(SimpleGrantedAuthority("ROLE_${user.role.name}"))
                            )
                    }
                }
            }
        }
        filterChain.doFilter(request, response)
    }
}