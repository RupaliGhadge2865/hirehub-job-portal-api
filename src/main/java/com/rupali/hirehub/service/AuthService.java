package com.rupali.hirehub.service;

import com.rupali.hirehub.dto.AuthResponse;
import com.rupali.hirehub.dto.LoginRequest;
import com.rupali.hirehub.dto.RegisterRequest;
import com.rupali.hirehub.entity.Role;
import com.rupali.hirehub.entity.User;
import com.rupali.hirehub.exception.BadRequestException;
import com.rupali.hirehub.exception.DuplicateResourceException;
import com.rupali.hirehub.repository.UserRepository;
import com.rupali.hirehub.security.CustomUserDetailsService;
import com.rupali.hirehub.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailsService userDetailsService;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, CustomUserDetailsService userDetailsService,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (request.role() == Role.ADMIN) {
            throw new BadRequestException("ADMIN accounts cannot be created through sign-up");
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("An account with this email already exists");
        }

        User user = new User(request.name().trim(), email, passwordEncoder.encode(request.password()), request.role());
        userRepository.save(user);

        UserDetails details = userDetailsService.loadUserByUsername(email);
        return AuthResponse.bearer(jwtService.generateToken(details), user.getName(), email, user.getRole());
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        // Throws BadCredentialsException (-> 401) if the email or password is wrong.
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));

        User user = userRepository.findByEmail(email).orElseThrow();
        UserDetails details = userDetailsService.loadUserByUsername(email);
        return AuthResponse.bearer(jwtService.generateToken(details), user.getName(), email, user.getRole());
    }
}
