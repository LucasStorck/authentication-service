package com.lucas.auth.services;

import com.lucas.auth.dtos.CreateUserDto;
import com.lucas.auth.dtos.UpdateUserDto;
import com.lucas.auth.dtos.UserResponseDto;
import com.lucas.auth.entities.RoleType;
import com.lucas.auth.entities.User;
import com.lucas.auth.exceptions.UserNotFoundException;
import com.lucas.auth.exceptions.UsernameAlreadyExistsException;
import com.lucas.auth.repositories.RoleRepository;
import com.lucas.auth.repositories.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class UserService {

  private final UserRepository userRepository;
  private final RoleRepository roleRepository;
  private final PasswordEncoder passwordEncoder;
  private final UserAccessPolicy accessPolicy;

  public UserService(UserRepository userRepository, RoleRepository roleRepository,
      PasswordEncoder passwordEncoder, UserAccessPolicy accessPolicy) {
    this.userRepository = userRepository;
    this.roleRepository = roleRepository;
    this.passwordEncoder = passwordEncoder;
    this.accessPolicy = accessPolicy;
  }

  @Transactional
  public void create(CreateUserDto dto) {
    if (userRepository.findByUsername(dto.username()).isPresent()) {
      throw new UsernameAlreadyExistsException(dto.username());
    }

    User user = new User();
    user.setUsername(dto.username());
    user.setEmail(dto.email());
    user.setPassword(passwordEncoder.encode(dto.password()));
    user.setRoles(Set.of(roleRepository.findByName(RoleType.USER.name())));
    userRepository.save(user);
  }

  @Transactional(readOnly = true)
  public List<UserResponseDto> findAll() {
    return userRepository.findAll().stream()
        .map(UserResponseDto::from)
        .toList();
  }

  @Transactional(readOnly = true)
  public UserResponseDto findByUsername(String username, Authentication requester) {
    return UserResponseDto.from(findAccessibleUser(username, requester));
  }

  @Transactional
  public void update(String username, UpdateUserDto dto, Authentication requester) {
    User user = findAccessibleUser(username, requester);

    if (dto.username() != null) {
      user.setUsername(dto.username());
    }
    if (dto.email() != null) {
      user.setEmail(dto.email());
    }
    if (dto.password() != null) {
      user.setPassword(passwordEncoder.encode(dto.password()));
    }
    userRepository.save(user);
  }

  @Transactional
  public void delete(String username, Authentication requester) {
    userRepository.delete(findAccessibleUser(username, requester));
  }

  private User findAccessibleUser(String username, Authentication requester) {
    User user = userRepository.findByUsername(username)
        .orElseThrow(() -> new UserNotFoundException(username));
    accessPolicy.checkCanAccess(user, requester);
    return user;
  }
}
