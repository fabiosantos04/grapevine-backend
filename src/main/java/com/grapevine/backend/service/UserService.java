package com.grapevine.backend.service;

import com.grapevine.backend.dto.user.CreateUserRequest;
import com.grapevine.backend.dto.user.UserResponse;
import com.grapevine.backend.email.EmailService;
import com.grapevine.backend.model.User;
import com.grapevine.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    private final EmailService emailService;

    public UserResponse create(CreateUserRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {

            throw new RuntimeException(
                    "Email already exists"
            );
        }

        String generatedPassword =
                UUID.randomUUID()
                        .toString()
                        .substring(0, 8);
        
        System.out.println("Generated password: " + generatedPassword);

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(
                        passwordEncoder.encode(
                                generatedPassword
                        )
                )
                .role(request.getRole())
                .enabled(true)
                .build();

        User savedUser =
                userRepository.save(user);

        try {
            emailService.sendUserCredentials(
                    savedUser.getEmail(),
                    savedUser.getFullName(),
                    generatedPassword
            );
        } catch (Exception e) {
            System.out.println("Error sending email");
        }

        return UserResponse.builder()
                .id(savedUser.getId())
                .fullName(savedUser.getFullName())
                .email(savedUser.getEmail())
                .role(savedUser.getRole())
                .enabled(savedUser.getEnabled())
                .build();
    }

    public List<UserResponse> findAll() {

        return userRepository.findAll()
                .stream()
                .map(user ->
                        UserResponse.builder()
                                .id(user.getId())
                                .fullName(user.getFullName())
                                .email(user.getEmail())
                                .role(user.getRole())
                                .enabled(user.getEnabled())
                                .build()
                )
                .toList();
    }
}