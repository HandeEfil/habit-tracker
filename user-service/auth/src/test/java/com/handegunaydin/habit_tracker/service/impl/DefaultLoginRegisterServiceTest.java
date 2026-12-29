package com.handegunaydin.habit_tracker.service.impl;

import com.handegunaydin.habit_tracker.dto.*;
import com.handegunaydin.habit_tracker.entity.User;
import com.handegunaydin.habit_tracker.entity.VerificationToken;
import com.handegunaydin.habit_tracker.enums.NotificationChannelType;
import com.handegunaydin.habit_tracker.enums.TokenType;
import com.handegunaydin.habit_tracker.exception.TooManyRequestsException;
import com.handegunaydin.habit_tracker.exception.UserBlockedException;
import com.handegunaydin.habit_tracker.jwt.JwtService;
import com.handegunaydin.habit_tracker.mapper.UserMapper;
import com.handegunaydin.habit_tracker.repository.RefreshTokenRepository;
import com.handegunaydin.habit_tracker.repository.UserRepository;
import com.handegunaydin.habit_tracker.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DefaultLoginRegisterServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UserMapper userMapper;

    @Mock
    private JwtService jwtService;
    @Mock
    private AuthService authService;
    @Mock
    private LoginAttemptService loginAttemptService;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private RedisTokenService redisTokenService;
    @Mock
    private OutboxService outboxService;
    @Mock
    private VerificationService verificationService;

    @InjectMocks
    private DefaultLoginRegisterService loginRegisterService;


    // Register tests

    @Test
    void register_shouldThrowException_whenCooldownAlreadyAcquired() {
        UserRegisterDTO userRegisterDTO = new UserRegisterDTO("Test",
                "Test123.",
                "test@test.com",
                "5555555555", List.of(NotificationChannelType.INAPP, NotificationChannelType.EMAIL), LocalDate.now().minusYears(18)
        );

        when(loginAttemptService.tryAcquireRegisterCooldown("test@test.com")).thenReturn(false);
        assertThrows(TooManyRequestsException.class, () -> loginRegisterService.register(userRegisterDTO));
    }

    @Test
    void register_shouldCreateVerificationToken_whenNewUserRegistered() {
        UserRegisterDTO userRegisterDTO = new UserRegisterDTO("Test",
                "Test123.",
                "test@test.com",
                "5555555555", List.of(NotificationChannelType.INAPP, NotificationChannelType.EMAIL), LocalDate.now().minusYears(18)
        );
        User userMock = new User();
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);

        when(loginAttemptService.tryAcquireRegisterCooldown("test@test.com")).thenReturn(true);
        when(userRepository.findByMail("test@test.com")).thenReturn(Optional.empty());
        when(userMapper.toEntity(userRegisterDTO)).thenReturn(userMock);
        when(passwordEncoder.encode(any())).thenReturn("new-pass-hash");
        when(userRepository.save(userMock)).thenReturn(userMock);
        loginRegisterService.register(userRegisterDTO);
        verify(verificationService, times(1)).createVerificationToken(userMock);
        verify(userRepository).save(captor.capture());
        assertEquals("new-pass-hash", captor.getValue().getEncodedPassword());

    }

    @Test
    void register_shouldUpdatePassword_whenEmailAlreadyExists() {
        UserRegisterDTO userRegisterDTO = new UserRegisterDTO("Test",
                "Test123.",
                "test@test.com",
                "5555555555", List.of(NotificationChannelType.INAPP, NotificationChannelType.EMAIL), LocalDate.now().minusYears(18)
        );

        User userMock = new User();
        userMock.setEncodedPassword("old-pass-encoded");
        ArgumentCaptor<User> passCaptor = ArgumentCaptor.forClass(User.class);

        when(loginAttemptService.tryAcquireRegisterCooldown("test@test.com")).thenReturn(true);
        when(userRepository.findByMail("test@test.com")).thenReturn(Optional.of(userMock));
        when(passwordEncoder.encode(userRegisterDTO.password())).thenReturn("new-pass-encoded");

        loginRegisterService.register(userRegisterDTO);

        verify(userRepository).save(passCaptor.capture());
        verify(verificationService, times(1)).revokeExistingTokens(userMock);
        verify(verificationService, times(1)).createVerificationToken(userMock);
        assertEquals("new-pass-encoded", passCaptor.getValue().getEncodedPassword());

    }

    @Test
    void register_shouldSaveOutboxEvent_whenUserIsAlreadyActive() {
        UserRegisterDTO userRegisterDTO = new UserRegisterDTO("Test",
                "Test123.",
                "test@test.com",
                "5555555555", List.of(NotificationChannelType.INAPP, NotificationChannelType.EMAIL), LocalDate.now().minusYears(18)
        );
        User userMock = new User();
        userMock.setEncodedPassword("old-pass-encoded");
        userMock.setEnabled(true);
        ArgumentCaptor<User> passCaptor = ArgumentCaptor.forClass(User.class);

        when(loginAttemptService.tryAcquireRegisterCooldown("test@test.com")).thenReturn(true);
        when(userRepository.findByMail("test@test.com")).thenReturn(Optional.of(userMock));

        loginRegisterService.register(userRegisterDTO);

        verify(outboxService, times(1)).createOutboxEvent(any(ChannelDistributorDomainEvent.class));
        verify(userRepository, never()).save(any(User.class));
        verify(verificationService, never()).createVerificationToken(any(User.class));

    }

    //register verify

    @Test
    void verifyRegister_shouldThrowException_WhenTokenInvalid() {
        RegisterVerifyDTO registerVerifyDTO = new RegisterVerifyDTO("raw_token", "password");
        when(verificationService.revokeToken(registerVerifyDTO.rawToken())).thenReturn(0);
        assertThrows(BadCredentialsException.class, () -> loginRegisterService.verifyRegister(registerVerifyDTO));
    }

    @Test
    void verifyRegister_shouldThrowException_WhenPasswordMismatch() {
        User user = mock(User.class);
        VerificationToken verificationToken = new VerificationToken();
        verificationToken.setTokenHash("raw_token_hashed");
        verificationToken.setTokenType(TokenType.REGISTER);
        verificationToken.setUser(user);
        RegisterVerifyDTO registerVerifyDTO = new RegisterVerifyDTO("raw_token", "password");
        when(verificationService.revokeToken(registerVerifyDTO.rawToken())).thenReturn(1);
        when(verificationService.getVerificationToken(registerVerifyDTO.rawToken())).thenReturn(Optional.of(verificationToken));
        when(passwordEncoder.matches(registerVerifyDTO.password(), user.getEncodedPassword())).thenReturn(false);
        assertThrows(BadCredentialsException.class, () -> loginRegisterService.verifyRegister(registerVerifyDTO));
        verify(userRepository, never()).save(any());
        verify(outboxService, never()).createOutboxEvent(any(ChannelDistributorDomainEvent.class));
    }


    @Test
    void verifyRegister_shouldSaveEventExpireToken_WhenPasswordMatch() {
        User user = mock(User.class);
        VerificationToken verificationToken = new VerificationToken();
        verificationToken.setTokenHash("raw_token_hashed");
        verificationToken.setTokenType(TokenType.REGISTER);
        verificationToken.setUser(user);
        RegisterVerifyDTO registerVerifyDTO = new RegisterVerifyDTO("raw_token", "password");
        when(verificationService.revokeToken(registerVerifyDTO.rawToken())).thenReturn(1);
        when(verificationService.getVerificationToken(registerVerifyDTO.rawToken())).thenReturn(Optional.of(verificationToken));
        when(passwordEncoder.matches(registerVerifyDTO.password(), user.getEncodedPassword())).thenReturn(true);

        loginRegisterService.verifyRegister(registerVerifyDTO);

        verify(outboxService, times(1)).createOutboxEvent(any(ChannelDistributorDomainEvent.class));
        verify(userRepository, times(1)).save(any());
    }


    //login Tests

    @Test
    void shouldReturnToken_whenCredentialsAreValid() {
        UUID sessionID = UUID.randomUUID();
        UserLoginDTO userLoginDTO = new UserLoginDTO(
                "test@test.com", "Test123.");
        User user = new User();
        user.setEnabled(true);
        user.setEncodedPassword("Test123._hashed");
        when(userRepository.findByMail(userLoginDTO.mail())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(userLoginDTO.password(), "Test123._hashed")).thenReturn(true);

        when(jwtService.generateToken(eq(userLoginDTO.mail()), eq(user.getRoles()), any(UUID.class))).thenReturn("Test123._generated_token");
        when(authService.generateRefreshToken(eq(userLoginDTO.mail()), any(UUID.class))).thenReturn("Test123._generated_refresh_token");
        assertEquals(new UserLoginResponseDTO("test@test.com", "Test123._generated_token", "Test123._generated_refresh_token"), loginRegisterService.login(userLoginDTO));
    }

    @Test
    void shouldThrowException_whenUserNotFound() {
        UserLoginDTO userLoginDTO = new UserLoginDTO(
                "test@test.com", "Test123.");
        when(userRepository.findByMail(userLoginDTO.mail())).thenReturn(Optional.empty());
        assertThrows(BadCredentialsException.class, () -> loginRegisterService.login(userLoginDTO));

    }

    @Test
    void shouldThrowException_whenPasswordIsWrong() {
        UserLoginDTO userLoginDTO = new UserLoginDTO(
                "test@test.com", "Test123.");
        User user = new User();
        user.setEnabled(true);
        user.setEncodedPassword("Test123._hashed");
        when(userRepository.findByMail(userLoginDTO.mail())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(userLoginDTO.password(), "Test123._hashed")).thenReturn(false);
        assertThrows(BadCredentialsException.class, () -> loginRegisterService.login(userLoginDTO));

    }

    @Test
    void shouldThrowException_whenAccountIsLocked() {
        UserLoginDTO userLoginDTO = new UserLoginDTO(
                "test@test.com", "Test123.");
        User user = new User();
        user.setEncodedPassword("Test123._hashed");
        when(userRepository.findByMail(userLoginDTO.mail())).thenReturn(Optional.of(user));
        when(loginAttemptService.IsAccountLocked(userLoginDTO.mail())).thenReturn(true);
        assertThrows(UserBlockedException.class, () -> loginRegisterService.login(userLoginDTO));

    }
    //logout tests

    @Test
    void shouldProvideParameter_whenUserLogout() {
        UUID sessionId = UUID.randomUUID();
        when(jwtService.extractSessionId(any())).thenReturn(sessionId.toString());
        when(refreshTokenRepository.revokeCurrentSession(any(), any())).thenReturn(1);
        doNothing().when(redisTokenService).disableAccessToken("access-token");
        loginRegisterService.logout("test@test.com", "access-token");
        verify(refreshTokenRepository, times(1)).revokeCurrentSession("test@test.com", sessionId);
        verify(redisTokenService, times(1)).disableAccessToken("access-token");
    }


    //logout all devices test

    @Test
    void shouldProvideParameter_whenUserLogoutAllDevices() {
        when(authService.revokeAllForUser("test@test.com")).thenReturn(1);
        doNothing().when(redisTokenService).disableAllAccessTokensForUser("test@test.com");
        loginRegisterService.logoutAllDevices("test@test.com");
        verify(authService, times(1)).revokeAllForUser("test@test.com");
        verify(redisTokenService, times(1)).disableAllAccessTokensForUser("test@test.com");
    }

    //change password

    @Test
    void changePassword_shouldThrowException_WhenUserNotFound() {
        when(userRepository.findByMail("test@test.com")).thenReturn(Optional.empty());
        ChangePasswordDTO changePasswordDTO = new ChangePasswordDTO("oldPassword", "newPassword");
        assertThrows(BadCredentialsException.class, () -> loginRegisterService.changePassword(changePasswordDTO, "test@test.com", "access-token"));

    }

    @Test
    void changePassword_shouldPublishEvent_WhenPasswordMismatch() {
        when(userRepository.findByMail("test@test.com")).thenReturn(Optional.of(new User()));
        when(jwtService.extractSessionId("access-token")).thenReturn("session-id");
        when(passwordEncoder.matches(any(), any())).thenReturn(false);
        ChangePasswordDTO changePasswordDTO = new ChangePasswordDTO("oldPassword", "newPassword");
        assertThrows(BadCredentialsException.class, () -> loginRegisterService.changePassword(changePasswordDTO, "test@test.com", "access-token"));
        verify(outboxService, times(1)).createOutboxEvent(any(SecurityEvent.class));
        verify(userRepository, never()).save(any(User.class));


    }

    @Test
    void changePassword_shouldPublishEvent_WhenPasswordMatch() {
        when(userRepository.findByMail("test@test.com")).thenReturn(Optional.of(new User()));
        when(jwtService.extractSessionId("access-token")).thenReturn(String.valueOf(UUID.randomUUID()));
        when(passwordEncoder.matches(any(), any())).thenReturn(true);
        when(refreshTokenRepository.revokeAllExceptCurrent(any(), any())).thenReturn(2);
        ChangePasswordDTO changePasswordDTO = new ChangePasswordDTO("oldPassword", "newPassword");
        loginRegisterService.changePassword(changePasswordDTO, "test@test.com", "access-token");
        verify(outboxService, times(1)).createOutboxEvent(any(SecurityEvent.class));

    }

    @Test
    void changePassword_shouldSaveNewPassword_WhenPasswordMatch() {
        when(userRepository.findByMail("test@test.com")).thenReturn(Optional.of(new User()));
        when(jwtService.extractSessionId("access-token")).thenReturn(String.valueOf(UUID.randomUUID()));
        when(passwordEncoder.matches(any(), any())).thenReturn(true);
        when(refreshTokenRepository.revokeAllExceptCurrent(any(), any())).thenReturn(2);
        ChangePasswordDTO changePasswordDTO = new ChangePasswordDTO("oldPassword", "newPassword");
        loginRegisterService.changePassword(changePasswordDTO, "test@test.com", "access-token");
        verify(outboxService, times(1)).createOutboxEvent(any(SecurityEvent.class));
        verify(userRepository, times(1)).save(any(User.class));

    }


    //close account tests
    @Test
    void closeAccount_shouldThrowException_WhenUserNotFound() {
        when(userRepository.findByMail("test@test.com")).thenReturn(Optional.empty());
        assertThrows(BadCredentialsException.class, () -> loginRegisterService.closeAccount("test@test.com", "281501"));

    }

    @Test
    void closeAccount_shouldThrowException_WhenPasswordNotMatched() {
        when(userRepository.findByMail("test@test.com")).thenReturn(Optional.of(new User()));
        when(passwordEncoder.matches(any(), any())).thenReturn(false);
        assertThrows(BadCredentialsException.class, () -> loginRegisterService.closeAccount("test@test.com", "281501"));

    }

    @Test
    void shouldNotRevokeTokens_WhenPasswordNotMatched() {
        when(userRepository.findByMail("test@test.com")).thenReturn(Optional.of(new User()));
        when(passwordEncoder.matches(any(), any())).thenReturn(false);
        assertThrows(BadCredentialsException.class, () -> loginRegisterService.closeAccount("test@test.com", "281501"));
        verify(authService, never()).revokeAllForUser("test@test.com");
    }

    @Test
    void shouldNotSaveUser_WhenPasswordNotMatched() {
        when(userRepository.findByMail("test@test.com")).thenReturn(Optional.of(new User()));
        when(passwordEncoder.matches(any(), any())).thenReturn(false);
        assertThrows(BadCredentialsException.class, () -> loginRegisterService.closeAccount("test@test.com", "281501"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldUpdateUser_WhenPasswordMatched() {
        User user = new User();
        user.setEnabled(true);
        user.setEncodedPassword("Test123._hashed");
        user.setMail("test@test.com");
        when(userRepository.findByMail("test@test.com")).thenReturn(Optional.of(new User()));
        when(passwordEncoder.matches(any(), any())).thenReturn(true);
        when(userRepository.updateUserEnabled(any())).thenReturn(1);
        loginRegisterService.closeAccount("test@test.com", "281501");
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertFalse(captor.getValue().isEnabled());
    }

    @Test
    void shouldTriggerRevokeAllForUser_WhenPasswordMatched() {
        User user = new User();
        user.setEnabled(true);
        user.setEncodedPassword("Test123._hashed");
        user.setMail("test@test.com");
        userRepository.save(user);
        when(userRepository.findByMail("test@test.com")).thenReturn(Optional.of(new User()));
        when(passwordEncoder.matches(any(), any())).thenReturn(true);
        when(userRepository.updateUserEnabled(any())).thenReturn(1);

        loginRegisterService.closeAccount("test@test.com", "281501");

        verify(authService, times(1)).revokeAllForUser("test@test.com");
    }

}
