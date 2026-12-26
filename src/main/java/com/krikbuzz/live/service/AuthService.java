package com.krikbuzz.live.service;

import com.krikbuzz.live.dto.AuthResponse;
import com.krikbuzz.live.dto.LoginRequest;
import com.krikbuzz.live.dto.SignupRequest;
import com.krikbuzz.live.entity.Role;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.exception.ResourceConflictException;
import com.krikbuzz.live.repository.UserRepository;
import com.krikbuzz.live.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse signup(SignupRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String username = request.username().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResourceConflictException("An account with this email already exists");
        }
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ResourceConflictException("This username is already taken");
        }

        User user = userRepository.save(new User(
                email, username, passwordEncoder.encode(request.password()), Role.FAN));
        return createResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }
        return createResponse(user);
    }

    private AuthResponse createResponse(User user) {
        String token = jwtService.generateToken(user.getId(), user.getRole());
        return new AuthResponse(
                token,
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                new AuthResponse.UserInfo(
                        user.getId().toString(),
                        user.getEmail(),
                        user.getUsername(),
                        user.getUsername(),
                        user.getRole()));
    }
}
