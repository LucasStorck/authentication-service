package com.lucas.auth.services;

import com.lucas.auth.entities.RoleType;
import com.lucas.auth.entities.User;
import com.lucas.auth.exceptions.UserAccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Users may only access their own account; superusers may access any. */
@Component
public class UserAccessPolicy {

  private static final String SUPERUSER_AUTHORITY = "SCOPE_" + RoleType.SUPERUSER.name();

  public void checkCanAccess(User target, Authentication requester) {
    if (!isSuperuser(requester) && !isOwner(target, requester)) {
      throw new UserAccessDeniedException();
    }
  }

  private boolean isSuperuser(Authentication requester) {
    return requester.getAuthorities().stream()
        .anyMatch(authority -> SUPERUSER_AUTHORITY.equals(authority.getAuthority()));
  }

  // The token subject is the user id.
  private boolean isOwner(User target, Authentication requester) {
    return target.getId().toString().equals(requester.getName());
  }
}
