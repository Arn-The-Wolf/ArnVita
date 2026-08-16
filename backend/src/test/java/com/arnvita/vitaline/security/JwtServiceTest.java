package com.arnvita.vitaline.security;

import com.arnvita.vitaline.domain.Role;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService("unit-test-secret-key-must-be-long-enough", 3_600_000);
    }

    @Test
    void generatesAndParsesRoleClaims() {
        String token = jwtService.generateToken(42L, "ivan.p@example.net", Role.DOCTOR);

        assertThat(jwtService.isValid(token)).isTrue();
        assertThat(jwtService.userId(token)).isEqualTo(42L);
        assertThat(jwtService.role(token)).isEqualTo(Role.DOCTOR);
        assertThat(jwtService.parse(token).get("email", String.class)).isEqualTo("ivan.p@example.net");
    }

    @Test
    void rejectsTokenSignedWithADifferentSecret() {
        String token = jwtService.generateToken(1L, "a@b.c", Role.PATIENT);
        JwtService other = new JwtService("a-completely-different-signing-secret!!", 3_600_000);

        assertThat(other.isValid(token)).isFalse();
        assertThatThrownBy(() -> other.parse(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService shortLived = new JwtService("unit-test-secret-key-must-be-long-enough", 1);
        String token = shortLived.generateToken(9L, "exp@vitaline.clinic", Role.ADMIN);

        try {
            Thread.sleep(20);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }

        assertThat(shortLived.isValid(token)).isFalse();
        assertThatThrownBy(() -> shortLived.parse(token)).isInstanceOf(ExpiredJwtException.class);
    }
}
