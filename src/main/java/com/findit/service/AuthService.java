
package com.findit.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.findit.dto.UserLoginRequest;
import com.findit.dto.UserLoginResponse;
import com.findit.dto.UserRegistrationRequest;
import com.findit.dto.UserResponse;
import com.findit.entity.User;
import com.findit.enums.UserRole;
import com.findit.repository.UserRepository;
import com.findit.security.JwtService;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    // USER REGISTRATION
    public UserResponse register(UserRegistrationRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException(
                    "Email is already registered"
            );
        }

        User user = new User();

        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());

        user.setPassword(
                passwordEncoder.encode(request.getPassword())
        );

        user.setPhone(request.getPhone());
        user.setRole(UserRole.USER);

        User savedUser = userRepository.save(user);

        return new UserResponse(
                savedUser.getId(),
                savedUser.getFullName(),
                savedUser.getEmail(),
                savedUser.getPhone(),
                savedUser.getRole(),
                savedUser.getCreatedAt()
        );
    }

    // USER LOGIN
    public UserLoginResponse login(UserLoginRequest request) {

        // Find user by email.
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid email or password"
                ));

        // Compare entered password with stored BCrypt hash.
        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword()) || !user.isActive()) {

            throw new IllegalArgumentException(
                    "Invalid email or password"
            );
        }

        // Generate JWT after successful authentication.
        String token = jwtService.generateToken(user);

        // Return user details and token.
        return new UserLoginResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                token
        );
    }
}
