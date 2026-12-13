package com.lucas.auth.configs;

import com.lucas.auth.entities.RoleType;
import com.lucas.auth.entities.User;
import com.lucas.auth.repositories.RoleRepository;
import com.lucas.auth.repositories.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * Seeds a superuser with a well-known password. Only active with the {@code dev} profile (local
 * development) and {@code test} (integration tests), so it never runs by default.
 */
@Configuration
@Profile({"dev", "test"})
public class SuperuserConfig implements CommandLineRunner {

  private static final Logger log = LoggerFactory.getLogger(SuperuserConfig.class);
  private static final String USERNAME = "superuser";
  private static final String EMAIL = "superuser@email.com";
  private static final String PASSWORD = "123";

  private final RoleRepository roleRepository;
  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;

  public SuperuserConfig(RoleRepository roleRepository, UserRepository userRepository,
      PasswordEncoder passwordEncoder) {
    this.roleRepository = roleRepository;
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
  }

  @Override
  @Transactional
  public void run(String... args) {
    if (userRepository.findByUsername(USERNAME).isPresent()) {
      log.info("Superuser already exists");
      return;
    }

    var user = new User();
    user.setUsername(USERNAME);
    user.setEmail(EMAIL);
    user.setPassword(passwordEncoder.encode(PASSWORD));
    user.setRoles(Set.of(roleRepository.findByName(RoleType.SUPERUSER.name())));
    userRepository.save(user);
    log.warn("Seeded '{}' with a well-known password (dev/test profile only)", USERNAME);
  }
}
