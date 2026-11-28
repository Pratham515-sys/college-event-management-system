package com.college.events.service;

import com.college.events.dto.Dtos.*;
import com.college.events.exception.BusinessException;
import com.college.events.model.User;
import com.college.events.repository.UserRepository;
import com.college.events.security.JwtUtil;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil, AuthenticationManager authenticationManager) {
        this.userRepository = userRepository; this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil; this.authenticationManager = authenticationManager;
    }

    public AuthResponse register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email))
            throw new BusinessException("Email already registered");

        // Public sign-up may only create STUDENT or COORDINATOR accounts.
        // Admins are created by the system (see DataInitializer), never self-registered.
        User.Role role = request.getRole() != null ? request.getRole() : User.Role.STUDENT;
        if (role == User.Role.ADMIN)
            throw new BusinessException("Admin accounts cannot be self-registered");

        String phone = request.getPhone() != null && request.getPhone().isBlank() ? null : request.getPhone();

        User user = User.builder()
                .name(request.getName().trim())
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .phone(phone)
                .department(request.getDepartment())
                .role(role)
                .build();

        userRepository.save(user);
        return new AuthResponse(jwtUtil.generateToken(user), user.getEmail(), user.getName(), user.getRole());
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.getPassword()));
        User user = userRepository.findByEmail(email).orElseThrow();
        return new AuthResponse(jwtUtil.generateToken(user), user.getEmail(), user.getName(), user.getRole());
    }

    public UserResponse toUserResponse(User u) {
        return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getPhone(), u.getDepartment(),
                u.getRole(), u.getCreatedAt());
    }
}
