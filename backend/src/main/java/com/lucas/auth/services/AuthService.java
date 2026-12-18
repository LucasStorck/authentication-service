package com.lucas.auth.services;

import com.lucas.auth.dtos.LoginRequestDto;
import com.lucas.auth.dtos.LoginResponseDto;
import com.lucas.auth.dtos.RefreshRequestDto;
import com.lucas.auth.entities.User;
import com.lucas.auth.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class AuthService {

  private final AuthenticationManager authenticationManager;
  private final UserRepository userRepository;
  private final JwtService jwtService;
  private final JwtDecoder refreshTokenDecoder;

  public AuthService(AuthenticationManager authenticationManager, UserRepository userRepository,
      JwtService jwtService, @Qualifier("refreshTokenDecoder") JwtDecoder refreshTokenDecoder) {
    this.authenticationManager = authenticationManager;
    this.userRepository = userRepository;
    this.jwtService = jwtService;
    this.refreshTokenDecoder = refreshTokenDecoder;
  }

  public LoginResponseDto login(LoginRequestDto request) {
    authenticationManager.authenticate(
        new UsernamePasswordAuthenticationToken(request.username(), request.password()));

    User user = userRepository.findByUsername(request.username())
        .orElseThrow(() -> new BadCredentialsException("User not found"));

    return tokenResponse(user, jwtService.generateRefreshToken(user));
  }

  public LoginResponseDto refresh(RefreshRequestDto request) {
    Jwt jwt = decodeRefreshToken(request.refreshToken());
    User user = userRepository.findById(UUID.fromString(jwt.getSubject()))
        .orElseThrow(() -> new BadCredentialsException("User not found"));

    return tokenResponse(user, request.refreshToken());
  }

  // Fails for anything but a valid, unexpired token with token_use=refresh.
  private Jwt decodeRefreshToken(String refreshToken) {
    try {
      return refreshTokenDecoder.decode(refreshToken);
    } catch (JwtException e) {
      throw new BadCredentialsException("Invalid refresh token", e);
    }
  }

  private LoginResponseDto tokenResponse(User user, String refreshToken) {
    return new LoginResponseDto(
        jwtService.generateAccessToken(user),
        refreshToken,
        JwtService.ACCESS_TOKEN_TTL.toSeconds());
  }
}
