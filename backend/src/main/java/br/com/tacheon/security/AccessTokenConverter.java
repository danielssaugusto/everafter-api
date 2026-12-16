package br.com.tacheon.security;

import br.com.tacheon.account.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/** Confere no banco se o token ainda vale, para que logout e troca de senha tenham efeito imediato. */
@Component
@RequiredArgsConstructor
public class AccessTokenConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserRepository userRepository;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        Number version = jwt.getClaim(AccessTokenService.VERSION_CLAIM);
        if (version == null || !userRepository.isAccessTokenCurrent(userId, version.intValue())) {
            throw new InvalidBearerTokenException("Token revogado");
        }
        return UsernamePasswordAuthenticationToken.authenticated(new AuthenticatedUser(userId), null, List.of());
    }
}
