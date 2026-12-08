package com.lucas.auth.exceptions;

public class UserAccessDeniedException extends RuntimeException {

  public UserAccessDeniedException() {
    super("You cannot access other users' data");
  }
}
