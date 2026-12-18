package com.lucas.auth.configs;

import com.lucas.auth.services.JwtService;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/** Loads the RSA key pair and exposes the JWT encoder and the access/refresh decoders. */
@Configuration
public class JwtConfig {

  private final RSAPublicKey publicKey;
  private final RSAPrivateKey privateKey;

  public JwtConfig(@Value("${jwt.public-key}") String publicKeyPem,
      @Value("${jwt.private-key}") String privateKeyPem) {
    this.publicKey = parsePublicKey(publicKeyPem);
    this.privateKey = parsePrivateKey(privateKeyPem);
  }

  @Bean
  public JwtEncoder jwtEncoder() {
    var jwk = new RSAKey.Builder(publicKey).privateKey(privateKey).build();
    return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(jwk)));
  }

  /** Used by the resource server: only access tokens may authenticate API calls. */
  @Bean
  @Primary
  public JwtDecoder jwtDecoder() {
    return decoderFor(JwtService.ACCESS_TOKEN_USE);
  }

  /** Used by {@code /api/refresh}: only refresh tokens may be exchanged. */
  @Bean
  public JwtDecoder refreshTokenDecoder() {
    return decoderFor(JwtService.REFRESH_TOKEN_USE);
  }

  // Both token kinds are signed with the same key, so the signature alone can't tell them apart.
  private JwtDecoder decoderFor(String tokenUse) {
    var decoder = NimbusJwtDecoder.withPublicKey(publicKey).build();
    decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
        JwtValidators.createDefault(),
        new JwtClaimValidator<String>(JwtService.TOKEN_USE_CLAIM, tokenUse::equals)));
    return decoder;
  }

  private static RSAPublicKey parsePublicKey(String pem) {
    try {
      var keySpec = new X509EncodedKeySpec(decodePem(pem, "PUBLIC KEY"));
      return (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(keySpec);
    } catch (GeneralSecurityException | IllegalArgumentException e) {
      throw new IllegalStateException("Could not load the JWT public key", e);
    }
  }

  private static RSAPrivateKey parsePrivateKey(String pem) {
    try {
      var keySpec = new PKCS8EncodedKeySpec(decodePem(pem, "PRIVATE KEY"));
      return (RSAPrivateKey) KeyFactory.getInstance("RSA").generatePrivate(keySpec);
    } catch (GeneralSecurityException | IllegalArgumentException e) {
      throw new IllegalStateException("Could not load the JWT private key", e);
    }
  }

  private static byte[] decodePem(String pem, String label) {
    String base64 = pem
        .replace("-----BEGIN " + label + "-----", "")
        .replace("-----END " + label + "-----", "")
        .replaceAll("\\s+", "");
    return Base64.getDecoder().decode(base64);
  }
}
