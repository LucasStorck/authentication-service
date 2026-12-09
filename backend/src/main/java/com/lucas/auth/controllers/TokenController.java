package com.lucas.auth.controllers;

import com.lucas.auth.dtos.LoginRequestDto;
import com.lucas.auth.dtos.LoginResponseDto;
import com.lucas.auth.dtos.RefreshRequestDto;
import com.lucas.auth.services.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TokenController {

  private final AuthService authService;

  public TokenController(AuthService authService) {
    this.authService = authService;
  }

  @Operation(summary = "User Login", description = "Authenticates user and returns access and refresh tokens.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "Successful login."),
      @ApiResponse(responseCode = "401", description = "Invalid credentials.")
  })
  @PostMapping("/api/login")
  public ResponseEntity<LoginResponseDto> login(@RequestBody LoginRequestDto loginRequest) {
    return ResponseEntity.ok(authService.login(loginRequest));
  }

  @Operation(summary = "Refresh Token", description = "Generates a new access token using a valid refresh token.")
  @PostMapping("/api/refresh")
  public ResponseEntity<LoginResponseDto> refresh(@RequestBody RefreshRequestDto refreshRequest) {
    return ResponseEntity.ok(authService.refresh(refreshRequest));
  }
}
