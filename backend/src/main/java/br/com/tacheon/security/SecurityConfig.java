package br.com.tacheon.security;

import br.com.tacheon.shared.config.EverAfterProperties;
import br.com.tacheon.shared.error.ErrorCode;
import br.com.tacheon.shared.error.Problems;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;
import java.util.List;

/** Tudo é negado por padrão; só o que está listado como público dispensa autenticação. */
@Configuration
public class SecurityConfig {

    private static final String API_CSP = "default-src 'none'; frame-ancestors 'none'";
    private static final String DOCS_CSP =
            "default-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; frame-ancestors 'none'";
    private static final String[] API_DOCS_PATHS = {"/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**"};

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            AccessTokenConverter accessTokenConverter,
            Problems problems,
            EverAfterProperties properties) {
        boolean docsEnabled = properties.security().apiDocsEnabled();
        return http
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Sem sessão no servidor: a API autentica por cabeçalho e as rotas com cookie têm proteção própria.
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(requests -> {
                    requests.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();
                    requests.requestMatchers("/api/v1/auth/**", "/api/v1/public/**").permitAll();
                    requests.requestMatchers(HttpMethod.GET, "/actuator/health/**").permitAll();
                    if (docsEnabled) {
                        requests.requestMatchers(HttpMethod.GET, API_DOCS_PATHS).permitAll();
                    }
                    requests.requestMatchers("/api/v1/**").authenticated();
                    requests.anyRequest().denyAll();
                })
                .oauth2ResourceServer(server -> server
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(accessTokenConverter))
                        .authenticationEntryPoint((request, response, e) ->
                                problems.write(response, ErrorCode.INVALID_SESSION)))
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint((request, response, e) ->
                                problems.write(response, ErrorCode.INVALID_SESSION))
                        .accessDeniedHandler((request, response, e) ->
                                problems.write(response, ErrorCode.ACCESS_DENIED)))
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(docsEnabled ? DOCS_CSP : API_CSP))
                        .referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.NO_REFERRER)))
                .build();
    }

    /** Argon2id com os parâmetros mínimos recomendados pela OWASP: 19 MiB, 2 iterações, 1 thread. */
    @Bean
    PasswordEncoder passwordEncoder() {
        int saltBytes = 16;
        int hashBytes = 32;
        int parallelism = 1;
        int memoryKib = 19 * 1024;
        int iterations = 2;
        return new Argon2PasswordEncoder(saltBytes, hashBytes, parallelism, memoryKib, iterations);
    }

    @Bean
    JwtEncoder jwtEncoder(EverAfterProperties properties) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(signingKey(properties)));
    }

    @Bean
    JwtDecoder jwtDecoder(EverAfterProperties properties) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(signingKey(properties))
                .macAlgorithm(MacAlgorithm.HS256) // algoritmo fixo: impede troca por "none" ou outro
                .build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(AccessTokenService.ISSUER),
                new JwtClaimValidator<List<String>>(JwtClaimNames.AUD,
                        audience -> audience != null && audience.contains(AccessTokenService.AUDIENCE))));
        return decoder;
    }

    /** Impede que o Spring Boot crie um usuário padrão em memória. */
    @Bean
    UserDetailsService noDefaultUser() {
        return username -> {
            throw new UsernameNotFoundException("Autenticação apenas por token");
        };
    }

    private static SecretKey signingKey(EverAfterProperties properties) {
        return new SecretKeySpec(Base64.getDecoder().decode(properties.security().jwtSecret()), "HmacSHA256");
    }
}
