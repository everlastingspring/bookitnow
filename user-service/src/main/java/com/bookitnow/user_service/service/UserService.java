package com.bookitnow.user_service.service;

import com.bookitnow.user_service.dto.AuthRequest;
import com.bookitnow.user_service.dto.AuthResponse;
import com.bookitnow.user_service.dto.UpdateUserRequest;
import com.bookitnow.user_service.dto.UserRequest;
import com.bookitnow.user_service.dto.UserResponse;
import com.bookitnow.user_service.entity.User;
import com.bookitnow.user_service.exception.InvalidCredentialsException;
import com.bookitnow.user_service.exception.UserAlreadyExistsException;
import com.bookitnow.user_service.exception.UserNotFoundException;
import com.bookitnow.user_service.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserResponse registerUser(UserRequest request) {
        String normalizedPhone = normalizePhone(request.getPhone());

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserAlreadyExistsException("Email already registered: " + request.getEmail());
        }
        if (userRepository.existsByPhone(normalizedPhone)) {
            throw new UserAlreadyExistsException("Phone already registered: " + normalizedPhone);
        }

        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .phone(normalizedPhone)
                .build();

        User saved = userRepository.save(user);
        log.info("User registered successfully: {}", saved.getId());
        return mapToResponse(saved);
    }

    public UserResponse getUserById(String id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + id));
        return mapToResponse(user);
    }

    public AuthResponse login(AuthRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new InvalidCredentialsException("Invalid email or password");
        }

        String accessToken = jwtService.generateToken(user.getId(), user.getEmail());
        log.info("User logged in successfully: {}", user.getId());

        return AuthResponse.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .user(mapToResponse(user))
                .build();
    }

    public UserResponse getUserByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + email));
        return mapToResponse(user);
    }

    public UserResponse getCurrentUser(String id) {
        return getUserById(id);
    }

    public UserResponse updateCurrentUser(String authenticatedUserId, UpdateUserRequest request) {
        User user = userRepository.findById(authenticatedUserId)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + authenticatedUserId));
        String normalizedPhone = normalizePhone(request.getPhone());

        if (userRepository.existsByEmailAndIdNot(request.getEmail(), authenticatedUserId)) {
            throw new UserAlreadyExistsException("Email already registered: " + request.getEmail());
        }
        if (userRepository.existsByPhoneAndIdNot(normalizedPhone, authenticatedUserId)) {
            throw new UserAlreadyExistsException("Phone already registered: " + normalizedPhone);
        }

        user.setEmail(request.getEmail());
        user.setFullName(request.getFullName());
        user.setPhone(normalizedPhone);

        User saved = userRepository.save(user);
        log.info("User profile updated successfully: {}", saved.getId());
        return mapToResponse(saved);
    }

    private UserResponse mapToResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phone(user.getPhone())
                .createdAt(user.getCreatedAt())
                .build();
    }

    private String normalizePhone(String phone) {
        return phone == null ? null : phone.replace(" ", "").trim();
    }
}
