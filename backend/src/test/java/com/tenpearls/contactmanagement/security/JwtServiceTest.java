package com.tenpearls.contactmanagement.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tenpearls.contactmanagement.config.JwtConfig;
import com.tenpearls.contactmanagement.user.entity.User;
import java.time.Duration;
import java.time.Instant;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.util.ReflectionTestUtils;

class JwtServiceTest {

    // Fake keys that exist only for tests; they protect nothing real.
    private static final String TEST_SECRET = "dGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtMzItYnl0ZXM=";
    private static final String OTHER_SECRET = "YW5vdGhlci1zZWNyZXQtYW5vdGhlci1zZWNyZXQtMzI=";

    private final JwtConfig config = new JwtConfig();
    private JwtDecoder decoder;
    private JwtEncoder encoder;
    private User user;

    @BeforeEach
    void setUp() {
        SecretKey key = config.jwtSecretKey(TEST_SECRET);
        encoder = config.jwtEncoder(key);
        decoder = config.jwtDecoder(key);
        user = new User("ali@example.com", null, "hash");
        ReflectionTestUtils.setField(user, "id", 42L);
    }

    @Test
    void tokenCarriesTheUserIdAndLastsTheConfiguredTime() {
        JwtService service = new JwtService(encoder, 86400);

        Jwt decoded = decoder.decode(service.generateToken(user));

        assertThat(decoded.getSubject()).isEqualTo("42");
        assertThat(Duration.between(decoded.getIssuedAt(), decoded.getExpiresAt()))
                .isEqualTo(Duration.ofSeconds(86400));
    }

    @Test
    void tokenDoesNotContainPasswordOrEmailClaims() {
        JwtService service = new JwtService(encoder, 86400);

        Jwt decoded = decoder.decode(service.generateToken(user));

        assertThat(decoded.getClaims()).doesNotContainKeys("password", "passwordHash", "email");
    }

    @Test
    void expiredTokenIsRejected() {
        // Build a token that expired an hour ago, signed with the correct key.
        Instant twoHoursAgo = Instant.now().minus(Duration.ofHours(2));
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("contact-management")
                .issuedAt(twoHoursAgo)
                .expiresAt(twoHoursAgo.plus(Duration.ofHours(1)))
                .subject("42")
                .build();
        String expiredToken = encoder
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        assertThatThrownBy(() -> decoder.decode(expiredToken)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        JwtDecoder otherDecoder = config.jwtDecoder(config.jwtSecretKey(OTHER_SECRET));
        String token = new JwtService(encoder, 86400).generateToken(user);

        assertThatThrownBy(() -> otherDecoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void tooShortSecretIsRejected() {
        assertThatThrownBy(() -> config.jwtSecretKey("c2hvcnQ="))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at least 32 bytes");
    }

    @Test
    void secretThatIsNotBase64IsRejected() {
        assertThatThrownBy(() -> config.jwtSecretKey("not base64 !!"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Base64");
    }
}