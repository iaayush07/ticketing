package com.onerivet.ticketing.auth.service;

import com.onerivet.ticketing.auth.repository.UserRepository;
import com.onerivet.ticketing.auth.dto.LoginRequest;
import com.onerivet.ticketing.auth.dto.LoginResponse;
import com.onerivet.ticketing.auth.dto.RegisterRequest;
import com.onerivet.ticketing.auth.dto.UserResponse;
import com.onerivet.ticketing.auth.model.Role;
import com.onerivet.ticketing.auth.model.User;
import com.onerivet.ticketing.exception.DuplicateResourceException;
import lombok.AllArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserResponse register(RegisterRequest request){
        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email already registered");
        }

        User user = User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .phone(request.getPhone())
                .role(Role.CUSTOMER)
                .build();
        return toResponse(userRepository.save(user));
    }

    public LoginResponse login(LoginRequest request){
        String email = request.getEmail().trim().toLowerCase();

        User user = userRepository.findByEmail(email).orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if(!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())){
            throw new BadCredentialsException("Invalid email or password");
        }

        return LoginResponse.builder()
                .accessToken(jwtService.createToken(user))
                .tokenType("Bearer")
                .expiresIn(jwtService.getexpirySeconds())
                .build();
    }

    private UserResponse toResponse(User user){
        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phone(user.getPhone())
                .role(user.getRole())
                .build();
    }
}
