package com.example.enterprise.interfaces.rest;

import com.example.enterprise.application.port.AuthService;
import com.example.enterprise.application.port.PasswordResetService;
import com.example.enterprise.application.port.TwoFactorAuthService;
import com.example.enterprise.domain.exception.TwoFactorRequiredException;
import com.example.enterprise.interfaces.rest.dto.TotpCodeRequest;
import com.example.enterprise.interfaces.rest.dto.TotpSetupResponse;
import com.example.enterprise.interfaces.rest.dto.TwoFactorVerifyRequest;
import com.example.enterprise.domain.port.UserRepository;
import com.example.enterprise.domain.user.User;
import com.example.enterprise.application.port.TokenService;
import com.example.enterprise.interfaces.rest.dto.AuthResponse;
import com.example.enterprise.interfaces.rest.dto.ChangePasswordRequest;
import com.example.enterprise.interfaces.rest.dto.ForgotPasswordRequest;
import com.example.enterprise.interfaces.rest.dto.LoginRequest;
import com.example.enterprise.interfaces.rest.dto.ResetPasswordRequest;
import com.example.enterprise.interfaces.rest.dto.RegisterRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;
    private final TwoFactorAuthService twoFactorAuthService;
    private final TokenService tokenService;
    private final UserRepository userRepository;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthService.AuthTokens tokens = authService.register(
                request.username(),
                request.password(),
                request.roles()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(
                AuthResponse.of(tokens.accessToken(), tokens.refreshToken(), tokens.expiresInMs(), tokens.username())
        );
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        try {
            AuthService.AuthTokens tokens = authService.login(request.username(), request.password());
            return ResponseEntity.ok(
                    AuthResponse.of(tokens.accessToken(), tokens.refreshToken(), tokens.expiresInMs(), tokens.username())
            );
        } catch (TwoFactorRequiredException ex) {
            return ResponseEntity.ok(AuthResponse.twoFactorRequired(ex.getUsername(), ex.getChallengeToken()));
        }
    }

    @PostMapping("/2fa/setup")
    public ResponseEntity<TotpSetupResponse> setup2FA(Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        TwoFactorAuthService.TotpSetup setup = twoFactorAuthService.setup(user.id(), user.username());
        return ResponseEntity.ok(new TotpSetupResponse(setup.secret(), setup.qrUrl()));
    }

    @PostMapping("/2fa/enable")
    public ResponseEntity<Void> enable2FA(@Valid @RequestBody TotpCodeRequest request, Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        twoFactorAuthService.enable(user.id(), request.code());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/2fa/disable")
    public ResponseEntity<Void> disable2FA(@Valid @RequestBody TotpCodeRequest request, Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        twoFactorAuthService.disable(user.id(), request.code());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/2fa/verify")
    public ResponseEntity<AuthResponse> verify2FA(@Valid @RequestBody TwoFactorVerifyRequest request) {
        AuthService.AuthTokens tokens = authService.verifyTwoFactorLogin(
                request.twoFactorToken(), request.code());
        return ResponseEntity.ok(
                AuthResponse.of(tokens.accessToken(), tokens.refreshToken(), tokens.expiresInMs(), tokens.username())
        );
    }


    @PostMapping("/change-password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                               Authentication authentication) {
        authService.changePassword(
                authentication.getName(),
                request.currentPassword(),
                request.newPassword()
        );
        return ResponseEntity.noContent().build();
    }


    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7).trim();
            tokenService.revoke(token);
        }
        return ResponseEntity.noContent().build();
    }


    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        passwordResetService.requestReset(request.username());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.resetPassword(request.token(), request.newPassword());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@RequestParam String refreshToken) {
        if (!tokenService.isRefreshToken(refreshToken)) {
            throw new BadCredentialsException("Invalid refresh token");
        }

        String username = tokenService.extractUsername(refreshToken);
        if (!tokenService.isTokenValid(refreshToken, username)) {
            throw new BadCredentialsException("Refresh token expired or invalid");
        }

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BadCredentialsException("User no longer exists"));

        String newAccessToken = tokenService.generateAccessToken(user);
        long expiresInMs = tokenService.extractExpirationMillis(newAccessToken);

        return ResponseEntity.ok(AuthResponse.of(
                newAccessToken,
                refreshToken,
                expiresInMs,
                user.username()
        ));
    }
}
