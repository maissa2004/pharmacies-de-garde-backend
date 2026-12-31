package tn.pharmaciesdegarde.api.config

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.util.concurrent.ConcurrentHashMap

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class RateLimitFilter : OncePerRequestFilter() {

    private val limitedPaths = setOf(
        "/api/auth/login",
        "/api/auth/register",
        "/api/auth/register-pharmacien"
    )

    private val maxRequestsPerMinute = 20
    private val windowMs = 60_000L
    private val buckets = ConcurrentHashMap<String, ArrayDeque<Long>>()

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        if (request.method.equals("POST", ignoreCase = true) && request.requestURI in limitedPaths) {
            val ip = request.getHeader("X-Forwarded-For")?.substringBefore(",")?.trim()
                ?: request.remoteAddr ?: "unknown"
            val key = "$ip:${request.requestURI}"
            val now = System.currentTimeMillis()

            val deque = buckets.computeIfAbsent(key) { ArrayDeque() }
            val allowed = synchronized(deque) {
                while (deque.isNotEmpty() && now - deque.first() > windowMs) {
                    deque.removeFirst()
                }
                if (deque.size >= maxRequestsPerMinute) {
                    false
                } else {
                    deque.addLast(now)
                    true
                }
            }

            if (!allowed) {
                response.status = HttpStatus.TOO_MANY_REQUESTS.value()
                response.contentType = "application/json;charset=UTF-8"
                response.writer.write("""{"message":"Trop de tentatives. Veuillez réessayer dans une minute."}""")
                return
            }
        }
        filterChain.doFilter(request, response)
    }
}
