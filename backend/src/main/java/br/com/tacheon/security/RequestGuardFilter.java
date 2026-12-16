package br.com.tacheon.security;

import br.com.tacheon.shared.config.EverAfterProperties;
import br.com.tacheon.shared.error.ErrorCode;
import br.com.tacheon.shared.error.Problems;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Primeira barreira: recusa excesso de requisições e corpos grandes antes de qualquer processamento caro. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
@RequiredArgsConstructor
public class RequestGuardFilter extends OncePerRequestFilter {

    private static final long MAX_BODY_BYTES = 256 * 1024L;
    private static final String AUTH_PATH = "/api/v1/auth/";
    private static final String REFRESH_PATH = AUTH_PATH + "refresh";
    private static final String PUBLIC_PATH = "/api/v1/public/";

    private final RateLimiter rateLimiter;
    private final EverAfterProperties properties;
    private final Problems problems;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (isOverLimit(request)) {
            response.setHeader(HttpHeaders.RETRY_AFTER, "60");
            problems.write(response, ErrorCode.TOO_MANY_REQUESTS);
            return;
        }
        if (hasUnacceptableBody(request)) {
            problems.write(response, ErrorCode.PAYLOAD_TOO_LARGE);
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean isOverLimit(HttpServletRequest request) {
        EverAfterProperties.RateLimit limits = properties.security().rateLimit();
        String path = request.getRequestURI();
        String ip = request.getRemoteAddr();
        if (path.startsWith(AUTH_PATH) && !path.equals(REFRESH_PATH)) {
            return !rateLimiter.tryAcquire("auth:" + ip, limits.authPerMinute());
        }
        if (path.startsWith(PUBLIC_PATH)) {
            return !rateLimiter.tryAcquire("public:" + ip, limits.publicPerMinute());
        }
        return !rateLimiter.tryAcquire("general:" + ip, limits.generalPerMinute());
    }

    /** Corpos sem tamanho declarado (chunked) também são recusados, pois driblariam o limite. */
    private static boolean hasUnacceptableBody(HttpServletRequest request) {
        return request.getContentLengthLong() > MAX_BODY_BYTES
                || request.getHeader(HttpHeaders.TRANSFER_ENCODING) != null;
    }
}
