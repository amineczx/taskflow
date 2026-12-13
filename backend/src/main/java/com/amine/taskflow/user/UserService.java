package com.amine.taskflow.user;

import com.amine.taskflow.common.exception.ApiException;
import com.amine.taskflow.user.dto.ChangePasswordRequest;
import com.amine.taskflow.user.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private final UserRepository users;
    private final UserMapper mapper;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher events;

    @Transactional(readOnly = true)
    public UserResponse getProfile(Long userId) {
        return mapper.toResponse(require(userId));
    }

    public UserResponse updateUsername(Long userId, String username) {
        User user = require(userId);
        if (!user.getUsername().equalsIgnoreCase(username) && users.existsByUsernameIgnoreCase(username)) {
            throw ApiException.conflict("username", "Ce nom d'utilisateur est déjà pris");
        }
        user.setUsername(username);
        return mapper.toResponse(user);
    }

    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = require(userId);
        checkPassword(user, "currentPassword", request.currentPassword());
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        events.publishEvent(new PasswordChangedEvent(userId));
    }

    public void delete(Long userId, String password) {
        User user = require(userId);
        checkPassword(user, "password", password);
        events.publishEvent(new AccountDeletionEvent(userId));
        users.delete(user);
    }

    /** A valid token whose account has since been deleted is no longer an authentication. */
    private User require(Long userId) {
        return users.findById(userId)
                .orElseThrow(() -> ApiException.unauthorized("Ce compte n'existe plus"));
    }

    // a 400 and not a 401: the session is fine, only the typed password is wrong
    private void checkPassword(User user, String field, String password) {
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw ApiException.invalidField(field, "Mot de passe incorrect");
        }
    }
}
