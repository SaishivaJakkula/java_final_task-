package com.example.shipment.service;

import com.example.shipment.dto.auth.CurrentUserResponse;
import com.example.shipment.dto.auth.LoginRequest;
import com.example.shipment.dto.auth.TokenResponse;
import com.example.shipment.entity.UserAccount;
import com.example.shipment.exception.ResourceNotFoundException;
import com.example.shipment.repository.UserAccountRepository;
import com.example.shipment.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserAccountRepository users;
    private final JwtService jwtService;

    /** Throws an AuthenticationException (mapped to 401) for a wrong email/password or a disabled account. */
    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim(), request.password()));
        UserAccount user = findUser(request.email().trim());
        log.info("User {} logged in", user.getEmail());
        return new TokenResponse(jwtService.generate(user.getEmail(), user.getRole().name()), "Bearer",
                jwtService.getExpirationSeconds(), user.getEmail(), user.getRole());
    }

    @Transactional(readOnly = true)
    public CurrentUserResponse currentUser(String email) {
        return CurrentUserResponse.from(findUser(email));
    }

    @Transactional(readOnly = true)
    public UserAccount findUser(String email) {
        return users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }
}
