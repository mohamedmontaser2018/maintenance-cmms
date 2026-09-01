package com.cmms.service;

import com.cmms.dto.user.UserResponse;
import com.cmms.entity.Role;
import com.cmms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers() {
        return userRepository.findAll().stream().map(this::toResponse).toList();
    }

    private UserResponse toResponse(com.cmms.entity.User user) {
        return new UserResponse(
                user.getId(), user.getUsername(), user.getEmail(), user.getFullName(), user.isActive(),
                user.getRoles().stream().map(Role::getName).collect(Collectors.toSet()));
    }
}
