package com.proofbox.service;

import com.proofbox.config.AppExceptions;
import com.proofbox.config.JwtService;
import com.proofbox.dto.AuthDtos;
import com.proofbox.entity.User;
import com.proofbox.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService,
        AuthenticationManager authenticationManager
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new AppExceptions.ConflictException("An account with this email already exists");
        }

        User user = new User(
            request.name().trim(),
            normalizedEmail,
            passwordEncoder.encode(request.password())
        );
        User saved = userRepository.save(user);
        String token = jwtService.generateToken(saved.getEmail(), saved.getId());
        return new AuthDtos.AuthResponse(token, "Bearer", toUserResponse(saved));
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        User user = getUserByEmail(normalizedEmail);
        String token = jwtService.generateToken(user.getEmail(), user.getId());
        return new AuthDtos.AuthResponse(token, "Bearer", toUserResponse(user));
    }

    @Transactional(readOnly = true)
    public User getUserByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new AppExceptions.ResourceNotFoundException("User account not found"));
    }

    public AuthDtos.UserResponse toUserResponse(User user) {
        return new AuthDtos.UserResponse(
            user.getId(),
            user.getName(),
            user.getEmail(),
            user.getCreatedAt()
        );
    }
}
