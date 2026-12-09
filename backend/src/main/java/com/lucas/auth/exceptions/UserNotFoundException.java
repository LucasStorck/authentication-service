package com.lucas.auth.exceptions;

public class UserNotFoundException extends RuntimeException {

  public UserNotFoundException(String username) {
    super("User not found: " + username);
  }
}
