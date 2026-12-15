package com.dimitrimonteiro.clinicflow.auth;

import com.dimitrimonteiro.clinicflow.auth.AuthDtos.LoginRequest;
import com.dimitrimonteiro.clinicflow.auth.AuthDtos.LoginResponse;
import com.dimitrimonteiro.clinicflow.user.AppUser;
import com.dimitrimonteiro.clinicflow.user.AppUserRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            AppUserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        AppUser user =
                users.findByEmailIgnoreCase(request.email())
                        .filter(
                                candidate ->
                                        passwordEncoder.matches(
                                                request.password(), candidate.getPasswordHash()))
                        // Same error for unknown email and wrong password: no account enumeration.
                        .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        return new LoginResponse(
                jwtService.issueToken(user), "Bearer", jwtService.expiration().toSeconds());
    }
}
