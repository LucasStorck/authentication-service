package com.lucas.auth.controllers;

import com.lucas.auth.dtos.CreateUserDto;
import com.lucas.auth.dtos.UpdateUserDto;
import com.lucas.auth.dtos.UserResponseDto;
import com.lucas.auth.services.UserService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/user")
public class UserController {

  private static final String SUPERUSER_ONLY = "hasAuthority('SCOPE_SUPERUSER')";
  private static final String ANY_ROLE = "hasAnyAuthority('SCOPE_SUPERUSER', 'SCOPE_USER')";

  private final UserService userService;

  public UserController(UserService userService) {
    this.userService = userService;
  }

  @Operation(summary = "Create a new user")
  @PostMapping
  public ResponseEntity<Void> createUser(@Valid @RequestBody CreateUserDto createUserDto) {
    userService.create(createUserDto);
    return ResponseEntity.status(HttpStatus.CREATED).build();
  }

  @Operation(summary = "List all users")
  @GetMapping
  @PreAuthorize(SUPERUSER_ONLY)
  public ResponseEntity<List<UserResponseDto>> getAllUsers() {
    return ResponseEntity.ok(userService.findAll());
  }

  @Operation(summary = "Get user by username")
  @GetMapping("/{username}")
  @PreAuthorize(ANY_ROLE)
  public ResponseEntity<UserResponseDto> getUserByUsername(@PathVariable String username,
      JwtAuthenticationToken token) {
    return ResponseEntity.ok(userService.findByUsername(username, token));
  }

  @Operation(summary = "Update user")
  @PutMapping("/{username}")
  @PreAuthorize(ANY_ROLE)
  public ResponseEntity<Void> updateUser(@PathVariable String username,
      @Valid @RequestBody UpdateUserDto updateUserDto, JwtAuthenticationToken token) {
    userService.update(username, updateUserDto, token);
    return ResponseEntity.ok().build();
  }

  @Operation(summary = "Delete user")
  @DeleteMapping("/{username}")
  @PreAuthorize(ANY_ROLE)
  public ResponseEntity<Void> deleteUser(@PathVariable String username, JwtAuthenticationToken token) {
    userService.delete(username, token);
    return ResponseEntity.noContent().build();
  }
}
