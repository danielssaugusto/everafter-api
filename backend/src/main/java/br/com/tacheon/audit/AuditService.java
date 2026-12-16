package br.com.tacheon.audit;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

/** Registra eventos sensíveis em uma tabela que a aplicação não consegue alterar nem apagar. */
@Service
@RequiredArgsConstructor
public class AuditService {

    private final JdbcClient jdbcClient;

    public void record(AuditType type, UUID userId) {
        record(type, userId, null);
    }

    public void record(AuditType type, UUID userId, UUID weddingId) {
        jdbcClient.sql("""
                        INSERT INTO audit_events (type, user_id, wedding_id, ip_address)
                        VALUES (:type, :userId, :weddingId, :ip)
                        """)
                .param("type", type.name())
                .param("userId", userId, java.sql.Types.OTHER)
                .param("weddingId", weddingId, java.sql.Types.OTHER)
                .param("ip", currentIp(), java.sql.Types.VARCHAR)
                .update();
    }

    private static String currentIp() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
                ? attributes.getRequest().getRemoteAddr()
                : null;
    }
}
