package com.amine.taskflow.user;

import com.amine.taskflow.common.security.CurrentUserId;
import com.amine.taskflow.user.dto.ChangePasswordRequest;
import com.amine.taskflow.user.dto.DeleteAccountRequest;
import com.amine.taskflow.user.dto.UpdateProfileRequest;
import com.amine.taskflow.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/me")
@RequiredArgsConstructor
@Tag(name = "Profile")
public class UserController {

    private final UserService userService;

    @PatchMapping
    @Operation(summary = "Change the username")
    public UserResponse update(@CurrentUserId Long userId, @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateUsername(userId, request.username());
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Change the password and revoke every session")
    public void changePassword(@CurrentUserId Long userId, @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(userId, request);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete the account (the password is asked again)")
    public void delete(@CurrentUserId Long userId, @Valid @RequestBody DeleteAccountRequest request) {
        userService.delete(userId, request.password());
    }
}
