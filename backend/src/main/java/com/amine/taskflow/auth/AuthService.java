package com.amine.taskflow.auth;

import com.amine.taskflow.auth.dto.AuthResponse;
import com.amine.taskflow.auth.dto.LoginRequest;
import com.amine.taskflow.auth.dto.RegisterRequest;
import com.amine.taskflow.common.exception.ApiException;
import com.amine.taskflow.common.security.SecureTokens;
import com.amine.taskflow.user.User;
import com.amine.taskflow.user.UserMapper;
import com.amine.taskflow.user.UserRepository;
import java.util.Locale;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

// no transaction here: each step commits on its own, and BCrypt never holds a database connection
@Service
public class AuthService {

    private final UserRepository users;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AccessTokenService accessTokens;
    private final RefreshTokenService refreshTokens;
    // compared against when the email is unknown, so that both failures take the same time
    private final String dummyHash;

    public AuthService(UserRepository users, UserMapper userMapper, PasswordEncoder passwordEncoder,
            AccessTokenService accessTokens, RefreshTokenService refreshTokens) {
        this.users = users;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.accessTokens = accessTokens;
        this.refreshTokens = refreshTokens;
        this.dummyHash = passwordEncoder.encode(SecureTokens.generate());
    }

    public AuthResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (users.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("email", "Un compte existe déjà avec cette adresse");
        }
        if (users.existsByUsernameIgnoreCase(request.username())) {
            throw ApiException.conflict("username", "Ce nom d'utilisateur est déjà pris");
        }
        User user = users.save(new User(email, request.username(), passwordEncoder.encode(request.password())));
        return session(user, refreshTokens.issue(user.getId()));
    }

    public AuthResponse login(LoginRequest request) {
        Optional<User> found = users.findByEmailIgnoreCase(normalize(request.email()));
        boolean matches = passwordEncoder.matches(request.password(),
                found.map(User::getPasswordHash).orElse(dummyHash));
        if (found.isEmpty() || !matches) {
            throw ApiException.unauthorized("Email ou mot de passe incorrect");
        }
        return session(found.get(), refreshTokens.issue(found.get().getId()));
    }

    public AuthResponse refresh(String refreshToken) {
        RefreshTokenService.Rotation rotation = refreshTokens.rotate(refreshToken);
        User user = users.findById(rotation.userId())
                .orElseThrow(() -> ApiException.unauthorized("Ce compte n'existe plus"));
        return session(user, rotation.refreshToken());
    }

    public void logout(String refreshToken) {
        refreshTokens.revoke(refreshToken);
    }

    private AuthResponse session(User user, String refreshToken) {
        return new AuthResponse(accessTokens.issue(user.getId()), refreshToken,
                accessTokens.lifetimeInSeconds(), userMapper.toResponse(user));
    }

    private static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
