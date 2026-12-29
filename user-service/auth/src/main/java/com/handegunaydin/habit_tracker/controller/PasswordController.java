package com.handegunaydin.habit_tracker.controller;

import com.handegunaydin.habit_tracker.dto.ChangePasswordDTO;
import com.handegunaydin.habit_tracker.service.LoginRegisterService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = "/api/auth")
@Tag(name = "Authentication", description = "Authentication and authorization endpoints")

public class PasswordController {
    private final LoginRegisterService loginRegisterService;

    public PasswordController(LoginRegisterService loginRegisterService) {
        this.loginRegisterService = loginRegisterService;
    }

    @PostMapping("/change-password")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity changePassword(@Valid @RequestBody ChangePasswordDTO changePasswordDTO, Authentication authentication, HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        String accessToken = authHeader.substring(7);
        loginRegisterService.changePassword(changePasswordDTO, authentication.getName(), accessToken);
        return ResponseEntity.status(HttpStatus.OK).build();
    }

    @PostMapping("/reset-password")
    public ResponseEntity resetPassword(Authentication authentication) {
        loginRegisterService.resetPasswordRequest(authentication.getName());
        return ResponseEntity
                .status(HttpStatus.OK)
                .build();
    }
}
