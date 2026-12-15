package com.todoapp.backend.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.todoapp.backend.auth.AuthProperties;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** 기존 앱(jose)과 같은 HS256 + AUTH_SECRET(UTF-8 바이트) 키 */
@Configuration
public class JwtConfig {

    @Bean
    SecretKey sessionSigningKey(AuthProperties props) {
        return new SecretKeySpec(props.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey sessionSigningKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(sessionSigningKey));
    }

    /** 서명과 만료(exp)를 검증 */
    @Bean
    JwtDecoder jwtDecoder(SecretKey sessionSigningKey) {
        return NimbusJwtDecoder.withSecretKey(sessionSigningKey).macAlgorithm(MacAlgorithm.HS256).build();
    }
}
