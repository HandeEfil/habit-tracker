package com.handegunaydin.habit_tracker.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.handegunaydin.habit_tracker.dto.ChannelDistributorDomainEvent;
import com.handegunaydin.habit_tracker.dto.UserLoginResponseDTO;
import com.handegunaydin.habit_tracker.entity.RefreshToken;
import com.handegunaydin.habit_tracker.entity.User;
import com.handegunaydin.habit_tracker.entity.VerificationToken;
import com.handegunaydin.habit_tracker.enums.OutboxEventType;
import com.handegunaydin.habit_tracker.enums.TokenType;
import com.handegunaydin.habit_tracker.repository.OutboxEventRepository;
import com.handegunaydin.habit_tracker.repository.RefreshTokenRepository;
import com.handegunaydin.habit_tracker.repository.UserRepository;
import com.handegunaydin.habit_tracker.repository.VerificationTokenRepository;
import com.handegunaydin.habit_tracker.service.OutboxService;
import com.handegunaydin.habit_tracker.service.RedisTokenService;
import com.handegunaydin.habit_tracker.service.TokenGenerator;
import com.jayway.jsonpath.JsonPath;
import com.redis.testcontainers.RedisContainer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@AutoConfigureMockMvc
@ActiveProfiles("test")
@SpringBootTest
public class AuthControllerTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    static RedisContainer redis = new RedisContainer(DockerImageName.parse("redis:7-alpine"));

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private TokenGenerator tokenGenerator;
    @Autowired
    private RefreshTokenRepository refreshTokenRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RedisTokenService redisTokenService;
    @Autowired
    private VerificationTokenRepository verificationTokenRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @MockitoSpyBean
    OutboxService outboxService;

    @Value("${habit_tracker.max_failed_login_attempt.count}")
    private int maxFailedLoginAttempts;


    @Container
    static KafkaContainer kafka =
            new KafkaContainer(
                    DockerImageName.parse("apache/kafka:3.8.0")
            );

    @DynamicPropertySource
    static void redisProps(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
        registry.add(
                "spring.kafka.bootstrap-servers",
                kafka::getBootstrapServers
        );
    }

    @BeforeEach
    void setUp() {
        stringRedisTemplate.getConnectionFactory().getConnection().serverCommands().flushAll();
        outboxEventRepository.deleteAll();
        verificationTokenRepository.deleteAll();
        userRepository.deleteAll();
        refreshTokenRepository.deleteAll();
    }

    @Test
    void register_shouldReturn400_whenEmailIsInvalid() throws Exception {
        registerUser("not-an-email", "Test123!")
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_shouldReturn202_whenRegisterIsSuccessful() throws Exception {
        registerUser("test1234@test.com", "Test123!").andExpect(status().isAccepted());
    }

    @Test
    void register_shouldReturn429_whenCooldownFailed() throws Exception {
        registerUser("test@test.com", "Test123!").andExpect(status().isAccepted());
        registerUser("test@test.com", "Test123!")
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void register_shouldSaveToken_whenUserSaved() throws Exception {
        registerUser("test@test.com", "Test123!")
                .andExpect(status().isAccepted());
        assertEquals(1, verificationTokenRepository.findAll().size());
        Optional<User> user = userRepository.findByMail("test@test.com");
        assertEquals(true, user.isPresent());
        assertTrue(passwordEncoder.matches("Test123!", user.get().getEncodedPassword()));
        assertEquals(1, outboxEventRepository.findAll().size());
        assertFalse(user.get().isEnabled());
    }

    @Test
    void register_shouldSendNewMail_whenUserNotVerified() throws Exception {
        registerUser("test@test.com", "Test1234!")
                .andExpect(status().isAccepted());
        stringRedisTemplate.getConnectionFactory().getConnection().serverCommands().flushAll();
        registerUser("test@test.com", "Test123!")
                .andExpect(status().isAccepted());
        assertTrue(userRepository.findByMail("test@test.com").isPresent());
        User user = userRepository.findByMail("test@test.com").get();
        assertTrue(passwordEncoder.matches("Test123!", user.getEncodedPassword()));
        assertEquals(2, verificationTokenRepository.findAll().size());
        assertEquals(1, verificationTokenRepository.findAll().stream().filter(v -> v.isRevoked()).count());
        assertEquals(2, outboxEventRepository.findAll().size());
    }

    @Test
    void register_shouldSendWarningMail_whenUserVerified() throws Exception {
        registerUser("test@test.com", "Test1234!")
                .andExpect(status().isAccepted());
        Optional<User> userOpt = userRepository.findByMail("test@test.com");
        assertTrue(userOpt.isPresent());
        User user = userOpt.get();
        user.setEnabled(true);
        userRepository.save(user);
        stringRedisTemplate.getConnectionFactory().getConnection().serverCommands().flushAll();
        registerUser("test@test.com", "Test123!")
                .andExpect(status().isAccepted());
        Optional<User> afterSaveUser = userRepository.findByMail("test@test.com");
        assertTrue(passwordEncoder.matches("Test1234!", afterSaveUser.get().getEncodedPassword()));
        assertEquals(1, verificationTokenRepository.findAll().size());
        assertEquals(2, outboxEventRepository.findAll().size());
        assertEquals(1, outboxEventRepository.findAll().stream().filter(event -> event.getPayload().contains("REGISTER_ATTEMPT")).count());
    }

    @Test
    void verifyRegister_shouldEnableUser_whenTokenIsValid() throws Exception {
        registerUser("test@test.com", "Test1234!")
                .andExpect(status().isAccepted());
        Optional<User> userOpt = userRepository.findByMail("test@test.com");
        assertTrue(userOpt.isPresent());
        verificationTokenRepository.deleteAll();
        VerificationToken verificationToken = new VerificationToken();
        verificationToken.setTokenType(TokenType.REGISTER);
        verificationToken.setUser(userOpt.get());
        verificationToken.setExpiresAt(3);
        String rawToken = tokenGenerator.generateRawToken();
        verificationToken.setTokenHash(tokenGenerator.getTokenHash(rawToken));
        verificationTokenRepository.save(verificationToken);
        verifyRegister(rawToken, "Test1234!").andExpect(status().isNoContent());
        User verifiedUser = userRepository.findByMail("test@test.com").get();
        assertTrue(verifiedUser.isEnabled());
        assertEquals(1, outboxEventRepository.findAll().stream().filter(event -> OutboxEventType.CHANNEL_DISTRIBUTOR.equals(event.getNotificationType())).count());
    }

    @Test
    void verifyRegister_shouldReturn401_whenTokenIsInvalid() throws Exception {
        registerUser("test@test.com", "Test1234!")
                .andExpect(status().isAccepted());
        Optional<User> userOpt = userRepository.findByMail("test@test.com");
        assertTrue(userOpt.isPresent());
        String rawToken = tokenGenerator.generateRawToken();
        verifyRegister(rawToken, "Test1234!").andExpect(status().isUnauthorized());
        User isUserUpdated = userRepository.findByMail("test@test.com").get();
        assertFalse(isUserUpdated.isEnabled());
    }


    @Test
    void verifyRegister_shouldReturn401_whenPasswordNotCorrect() throws Exception {
        registerUser("test@test.com", "Test1234!")
                .andExpect(status().isAccepted());
        Optional<User> userOpt = userRepository.findByMail("test@test.com");
        assertTrue(userOpt.isPresent());
        verificationTokenRepository.deleteAll();
        VerificationToken verificationToken = new VerificationToken();
        verificationToken.setTokenType(TokenType.REGISTER);
        verificationToken.setUser(userOpt.get());
        verificationToken.setExpiresAt(3);
        String rawToken = tokenGenerator.generateRawToken();
        verificationToken.setTokenHash(tokenGenerator.getTokenHash(rawToken));
        verificationTokenRepository.save(verificationToken);
        verifyRegister(rawToken, "Test12345!").andExpect(status().isUnauthorized());
        User verifiedUser = userRepository.findByMail("test@test.com").get();
        assertFalse(verifiedUser.isEnabled());
    }

    @Test
    void verifyRegister_shouldKeepTokenUsable_whenPasswordIsWrong() throws Exception {
        registerUser("test@test.com", "Test1234!")
                .andExpect(status().isAccepted());
        Optional<User> userOpt = userRepository.findByMail("test@test.com");
        assertTrue(userOpt.isPresent());
        verificationTokenRepository.deleteAll();
        VerificationToken verificationToken = new VerificationToken();
        verificationToken.setTokenType(TokenType.REGISTER);
        verificationToken.setUser(userOpt.get());
        verificationToken.setExpiresAt(3);
        String rawToken = tokenGenerator.generateRawToken();
        verificationToken.setTokenHash(tokenGenerator.getTokenHash(rawToken));
        verificationTokenRepository.save(verificationToken);
        verifyRegister(rawToken, "Test12345!").andExpect(status().isUnauthorized());
        User verifiedUserWithWrongPass = userRepository.findByMail("test@test.com").get();
        assertFalse(verifiedUserWithWrongPass.isEnabled());
        verifyRegister(rawToken, "Test1234!").andExpect(status().isNoContent());
        User verifiedUser = userRepository.findByMail("test@test.com").get();
        assertTrue(verifiedUser.isEnabled());
    }

    @Test
    void verifyRegister_shouldReturn401_whenTokenIsReused() throws Exception {
        registerUser("test@test.com", "Test1234!")
                .andExpect(status().isAccepted());
        Optional<User> userOpt = userRepository.findByMail("test@test.com");
        assertTrue(userOpt.isPresent());
        verificationTokenRepository.deleteAll();
        VerificationToken verificationToken = new VerificationToken();
        verificationToken.setTokenType(TokenType.REGISTER);
        verificationToken.setUser(userOpt.get());
        verificationToken.setExpiresAt(3);
        String rawToken = tokenGenerator.generateRawToken();
        verificationToken.setTokenHash(tokenGenerator.getTokenHash(rawToken));
        verificationTokenRepository.save(verificationToken);
        verifyRegister(rawToken, "Test1234!").andExpect(status().isNoContent());
        User verifiedUser = userRepository.findByMail("test@test.com").get();
        assertTrue(verifiedUser.isEnabled());
        verifyRegister(rawToken, "Test1234!").andExpect(status().isUnauthorized());

    }

    @Test
    void verifyRegister_shouldReturn401_whenTokenIsExpired() throws Exception {
        registerUser("test@test.com", "Test1234!")
                .andExpect(status().isAccepted());
        Optional<User> userOpt = userRepository.findByMail("test@test.com");
        assertTrue(userOpt.isPresent());
        verificationTokenRepository.deleteAll();
        VerificationToken verificationToken = new VerificationToken();
        verificationToken.setTokenType(TokenType.REGISTER);
        verificationToken.setUser(userOpt.get());
        verificationToken.setExpiresAt(0);
        String rawToken = tokenGenerator.generateRawToken();
        verificationToken.setTokenHash(tokenGenerator.getTokenHash(rawToken));
        verificationTokenRepository.save(verificationToken);
        verifyRegister(rawToken, "Test1234!").andExpect(status().isUnauthorized());
        User verifiedUser = userRepository.findByMail("test@test.com").get();
        assertFalse(verifiedUser.isEnabled());

    }

    @Test
    void verifyRegister_shouldReturn401_whenTokenTypeIsNotRegister() throws Exception {
        registerUser("test@test.com", "Test1234!")
                .andExpect(status().isAccepted());
        Optional<User> userOpt = userRepository.findByMail("test@test.com");
        assertTrue(userOpt.isPresent());
        verificationTokenRepository.deleteAll();
        VerificationToken verificationToken = new VerificationToken();
        verificationToken.setTokenType(TokenType.PASSWORD_RESET);
        verificationToken.setUser(userOpt.get());
        verificationToken.setExpiresAt(3);
        String rawToken = tokenGenerator.generateRawToken();
        verificationToken.setTokenHash(tokenGenerator.getTokenHash(rawToken));
        verificationTokenRepository.save(verificationToken);
        verifyRegister(rawToken, "Test1234!").andExpect(status().isUnauthorized());
        User verifiedUser = userRepository.findByMail("test@test.com").get();
        assertFalse(verifiedUser.isEnabled());

    }

    @Test
    void verifyRegister_shouldReturn400_whenRequestIsInvalid() throws Exception {
        registerUser("test@test.com", "Test1234!")
                .andExpect(status().isAccepted());
        Optional<User> userOpt = userRepository.findByMail("test@test.com");
        assertTrue(userOpt.isPresent());
        verificationTokenRepository.deleteAll();
        String rawToken = tokenGenerator.generateRawToken();
        verifyRegister(rawToken, "Test1234!").andExpect(status().isUnauthorized());
        User verifiedUser = userRepository.findByMail("test@test.com").get();
        assertFalse(verifiedUser.isEnabled());
    }

    @Test
    void verifyRegister_shouldRollback_whenOutboxFails() throws Exception {
        registerUser("test@test.com", "Test1234!")
                .andExpect(status().isAccepted());
        Optional<User> userOpt = userRepository.findByMail("test@test.com");
        assertTrue(userOpt.isPresent());
        verificationTokenRepository.deleteAll();
        VerificationToken verificationToken = new VerificationToken();
        verificationToken.setTokenType(TokenType.PASSWORD_RESET);
        verificationToken.setUser(userOpt.get());
        verificationToken.setExpiresAt(3);
        String rawToken = tokenGenerator.generateRawToken();
        verificationToken.setTokenHash(tokenGenerator.getTokenHash(rawToken));
        verificationTokenRepository.save(verificationToken);
        doThrow(new RuntimeException("outbox error")).when(outboxService).createOutboxEvent(any(ChannelDistributorDomainEvent.class));
        verifyRegister(rawToken, "Test1234!").andExpect(status().isUnauthorized());
        User verifiedUser = userRepository.findByMail("test@test.com").get();
        assertFalse(verifiedUser.isEnabled());

    }
/*    @Test
    void shouldReturn200_whenLoginIsSuccessful() throws Exception {
        registerUser("test@test.com", "Test123!");
        loginUser("test@test.com", "Test123!")
                .andExpect(status().isOk());
    }

    @Test
    void shouldReturn401_whenLoginWithWrongPassword() throws Exception {
        registerUser("test@test.com", "Test123!");
        loginUser("test@test.com", "Test1234!")
                .andExpect(status().isUnauthorized());

    }

    @Test
    void shouldReturn401_whenLoginWithNonExistentUser() throws Exception {
        loginUser("test123@test123.com", "Test1234!")
                .andExpect(status().isUnauthorized());
    }

    @Test
    void login_afterMaxFailedAttempts_returnsLockedEvenWithCorrectPassword() throws Exception {
        registerUser("blockedUser@block.com", "Test1234!");
        for (int i = 0; i < maxFailedLoginAttempts; i++) {
            loginUser("blockedUser@block.com", "Test12345!");
        }
        loginUser("blockedUser@block.com", "Test1234!").andExpect(status().isTooManyRequests());
    }

    @Test
    void login_whenCredentialsValid_shouldReturn200AndPersistRefreshToken() throws Exception {
        registerUser("test@test.com", "Test123!");
        loginUser("test@test.com", "Test123!")
                .andExpect(status().isOk()).andReturn();
        List<RefreshToken> tokenByTokenHashed = refreshTokenRepository.findRefreshTokenByEmail("test@test.com");
        assertFalse(tokenByTokenHashed.isEmpty());
    }

    @Test
    void login_whenCredentialsValid_shouldReturnRawTokenThatHashesToStoredValue() throws Exception {
        String rawToken = createUserAndGetRefreshToken();
        Optional<RefreshToken> tokenByTokenHashed = refreshTokenRepository.findRefreshTokenByTokenHashed(tokenGenerator.getTokenHash(rawToken));
        assertThat(tokenByTokenHashed).isPresent();
    }

    @Test
    void login_whenCredentialsInvalid_shouldReturn401AndNotPersistAnyToken() throws Exception {
        registerUser("test@test.com", "Test123!");
        loginUser("test@test.com", "Test1234!")
                .andExpect(status().isUnauthorized()).andReturn();
        List<RefreshToken> refreshTokenByEmail = refreshTokenRepository.findRefreshTokenByEmail("test@test.com");
        assertTrue(refreshTokenByEmail.isEmpty());

    }

    @Test
    void refreshEndpoint_whenRequestBodyMissingToken_shouldReturn400() throws Exception {
        String refreshJSON = """
                { }""";
        mockMvc.perform(post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(refreshJSON)).andExpect(status().isBadRequest());
    }

    @Test
    void refreshEndpoint_whenRequestBodyBlank_shouldReturn400() throws Exception {
        refreshToken("").andExpect(status().isBadRequest());
    }

    @Test
    void refresh_whenTokenValidNotRevokedNotExpired_shouldReturn200() throws Exception {
        String rawToken = createUserAndGetRefreshToken();
        refreshToken(rawToken)
                .andExpect(status().isOk());
    }

    @Test
    void refresh_whenTokenValid_shouldPersistNewTokenAndRevokeOld() throws Exception {
        String rawOldToken = createUserAndGetRefreshToken();
        String newRefreshToken = extractRefreshToken(refreshToken(rawOldToken));

        Optional<RefreshToken> refreshToken = getOptionalTokenFromRawToken(rawOldToken);
        Optional<RefreshToken> refreshTokenNew = getOptionalTokenFromRawToken(newRefreshToken);

        assertTrue(refreshToken.isPresent());
        assertTrue(refreshToken.get().isRevoked());
        assertTrue(refreshTokenNew.isPresent());
    }


    @Test
    void refresh_whenTokenValid_shouldReturnNewRawTokenThatHashesToNewStoredValue() throws Exception {
        String rawOldToken = createUserAndGetRefreshToken();
        String newRefreshToken = extractRefreshToken(refreshToken(rawOldToken));
        Optional<RefreshToken> refreshTokenNew = getOptionalTokenFromRawToken(newRefreshToken);

        assertTrue(refreshTokenNew.isPresent());

    }

    @Test
    void refresh_whenTokenValid_shouldSetReplacedByTokenIdCorrectly() throws Exception {
        String rawOldToken = createUserAndGetRefreshToken();
        String newRefreshToken = extractRefreshToken(refreshToken(rawOldToken));
        Optional<RefreshToken> refreshToken = getOptionalTokenFromRawToken(rawOldToken);
        Optional<RefreshToken> refreshTokenNew = getOptionalTokenFromRawToken(newRefreshToken);
        assertTrue(refreshToken.isPresent());
        assertTrue(refreshToken.get().isRevoked());
        assertTrue(refreshTokenNew.isPresent());
        assertEquals(refreshToken.get().getReplacedByTokenId(), refreshTokenNew.get().getId());
    }

    private Optional<RefreshToken> getOptionalTokenFromRawToken(String newRefreshToken) {
        String tokenHashNew = tokenGenerator.getTokenHash(newRefreshToken);
        return refreshTokenRepository.findRefreshTokenByTokenHashed(tokenHashNew);
    }

    @Test
    void refresh_whenTokenExpired_shouldReturn401() throws Exception {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setExpiresAt(Instant.now().minusMillis(90000L));
        refreshToken.setEmail("test@test.com");
        String rawToken = tokenGenerator.generateRawToken();
        String hashToken = tokenGenerator.getTokenHash(rawToken);
        refreshToken.setTokenHashed(hashToken);
        refreshTokenRepository.save(refreshToken);
        refreshToken(rawToken).andExpect(status().isUnauthorized());
    }

    @Test
    void refresh_whenTokenExpired_shouldNotCreateNewToken() throws Exception {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setExpiresAt(Instant.now().minusMillis(90000L));
        refreshToken.setEmail("test@test.com");
        String rawToken = tokenGenerator.generateRawToken();
        String hashToken = tokenGenerator.getTokenHash(rawToken);
        refreshToken.setTokenHashed(hashToken);
        refreshTokenRepository.save(refreshToken);
        long countBefore = refreshTokenRepository.count();
        refreshToken(rawToken).andExpect(status().isUnauthorized());
        long countAfter = refreshTokenRepository.count();
        assertEquals(countBefore, countAfter);

    }

    @Test
    void refresh_whenTokenExpired_shouldNotRevokeExpiredToken() throws Exception {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setExpiresAt(Instant.now().minusMillis(90000L));
        refreshToken.setEmail("test@test.com");
        String rawToken = tokenGenerator.generateRawToken();
        String hashToken = tokenGenerator.getTokenHash(rawToken);
        refreshToken.setTokenHashed(hashToken);
        refreshTokenRepository.save(refreshToken);
        refreshToken(rawToken).andExpect(status().isUnauthorized());
        Optional<RefreshToken> tokenByTokenHashed = refreshTokenRepository.findRefreshTokenByTokenHashed(hashToken);
        assertTrue(tokenByTokenHashed.isPresent());
        assertFalse(tokenByTokenHashed.get().isRevoked());

    }

    @Test
    void refresh_whenTokenRevoked_shouldReturn401() throws Exception {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setEmail("test@test.com");
        refreshToken.setExpiresAt(Instant.now().plusMillis(900000L));
        String rawToken = tokenGenerator.generateRawToken();
        String hashToken = tokenGenerator.getTokenHash(rawToken);
        refreshToken.setTokenHashed(hashToken);
        refreshToken.setRevoked(true);
        refreshTokenRepository.save(refreshToken);
        refreshToken(rawToken).andExpect(status().isUnauthorized());

    }

    @Test
    void refresh_whenTokenRevoked_shouldRevokeChainEndInDatabase() throws Exception {
        RefreshToken chainA = tokenCreator();
        assignTokenHash(chainA);

        RefreshToken chainB = tokenCreator();
        assignTokenHash(chainB);

        RefreshToken chainC = tokenCreator();
        String rawTokenC = assignTokenHash(chainC);

        refreshTokenRepository.save(chainA);
        refreshTokenRepository.save(chainB);
        refreshTokenRepository.save(chainC);
        chainB.setReplacedByTokenId(chainA.getId());
        chainC.setReplacedByTokenId(chainB.getId());
        chainB.setRevoked(true);
        chainC.setRevoked(true);

        refreshTokenRepository.save(chainB);
        refreshTokenRepository.save(chainC);
        refreshToken(rawTokenC).andExpect(status().isUnauthorized());
        Optional<RefreshToken> tokenByTokenHashed = refreshTokenRepository.findRefreshTokenByTokenHashed(chainA.getTokenHashed());
        assertTrue(tokenByTokenHashed.isPresent());
        assertTrue(tokenByTokenHashed.get().isRevoked());

    }

    @Test
    @WithMockUser(roles = "CUSTOMER", username = "test@test.com")
    void logout_whenPasswordIsSuccessful_Returns200() throws Exception {
        registerUser("test@test.com", "Test123!");
        UserLoginResponseDTO loginResponse = getLoginResponse("test@test.com", "Test123!");
        logout(loginResponse.token()).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER", username = "test@test.com")
    void logout_shouldRevokeCurrentSessionAndDisableAccessToken() throws Exception {
        registerUser("test@test.com", "Test123!");
        UserLoginResponseDTO loginResponse = getLoginResponse("test@test.com", "Test123!");
        logout(loginResponse.token()).andExpect(status().isOk());
        assertTrue(refreshTokenRepository.findAll().stream().findFirst().get().isRevoked());
        assertTrue(redisTokenService.isAccessTokenDisabled(loginResponse.token()));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER", username = "test@test.com")
    void logout_shouldNotDisableAccessToken_WhenNoRefreshTokenWasRevoked() throws Exception {
        registerUser("test@test.com", "Test123!");
        UserLoginResponseDTO loginResponse = getLoginResponse("test@test.com", "Test123!");
        refreshTokenRepository.deleteAll();
        logout(loginResponse.token()).andExpect(status().isOk());
        assertFalse(redisTokenService.isAccessTokenDisabled(loginResponse.token()));
    }


    @Test
    @WithMockUser(roles = "CUSTOMER", username = "test@test.com")
    void logout_shouldRevokeCurrentSessionNotOthers() throws Exception {
        registerUser("test@test.com", "Test123!");
        UserLoginResponseDTO firstSessionResponse = getLoginResponse("test@test.com", "Test123!");
        UserLoginResponseDTO secondSessionResponse = getLoginResponse("test@test.com", "Test123!");
        logout(secondSessionResponse.token()).andExpect(status().isOk());
        assertTrue(redisTokenService.isAccessTokenDisabled(secondSessionResponse.token()));
        assertFalse(redisTokenService.isAccessTokenDisabled(firstSessionResponse.token()));
        assertEquals(2, refreshTokenRepository.findAll().size());
        assertEquals(1, refreshTokenRepository.findAll().stream().filter(token -> token.isRevoked()).count());
    }


    @Test
    @WithMockUser(roles = "CUSTOMER", username = "test@test.com")
    void logoutAllDevices_shouldRevokeAllSessionsAndDisableAccessToken() throws Exception {
        registerUser("test@test.com", "Test123!");
        UserLoginResponseDTO firstDevice = getLoginResponse("test@test.com", "Test123!");
        UserLoginResponseDTO secondDevice = getLoginResponse("test@test.com", "Test123!");
        UserLoginResponseDTO thirdDevice = getLoginResponse("test@test.com", "Test123!");

        assertEquals(3, refreshTokenRepository.findAll().stream().filter(token -> !token.isRevoked()).count());
        logoutALLDevices("test@test.com");
        assertEquals(0, refreshTokenRepository.findAll().stream().filter(token -> !token.isRevoked()).count());
        assertTrue(redisTokenService.isAllAccessTokensForUserDisabled("test@test.com", Date.from(Instant.now().minusSeconds(600))));

    }

    @Test
    @WithMockUser(roles = "CUSTOMER", username = "test@test.com")
    void changePassword_shouldRevokeAllSessionsExceptCurrent() throws Exception {
        registerUser("test@test.com", "Test123!");
        UserLoginResponseDTO firstDevice = getLoginResponse("test@test.com", "Test123!");
        UserLoginResponseDTO secondDevice = getLoginResponse("test@test.com", "Test123!");
        UserLoginResponseDTO thirdDevice = getLoginResponse("test@test.com", "Test123!");

        assertEquals(3, refreshTokenRepository.findAll().stream().filter(token -> !token.isRevoked()).count());
        changePassword("Test123!", "Test1234!", thirdDevice.token());

    }


    @Test
    @WithMockUser(roles = "CUSTOMER", username = "test@test.com")
    void closeAccount_whenPasswordIsSuccessful_Returns200() throws Exception {
        registerUser("test@test.com", "Hande123!");
        loginUser("test@test.com", "Hande123!");
        closeAccount("Hande123!").andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER", username = "test@test.com")
    void closeAccount_whenPasswordIsSuccessful_UserDisabled() throws Exception {
        registerUser("test@test.com", "Hande123!");
        loginUser("test@test.com", "Hande123!");
        closeAccount("Hande123!").andExpect(status().isOk());
        Optional<User> user = userRepository.findByMail("test@test.com");
        assertTrue(user.isPresent());
        assertFalse(user.get().isEnabled());


    }

    @Test
    @WithMockUser(roles = "CUSTOMER", username = "test@test.com")
    void closeAccount_whenPasswordIsSuccessful_AllTokensRevoked() throws Exception {
        registerUser("test@test.com", "Hande123!");
        loginUser("test@test.com", "Hande123!");
        closeAccount("Hande123!").andExpect(status().isOk());
        long count = refreshTokenRepository.findRefreshTokenByEmail("test@test.com").stream().filter(Predicate.not(RefreshToken::isRevoked)).count();

        assertEquals(0L, count);


    }*/

    private ResultActions closeAccount(String password) throws Exception {
        String validJSON = """
                  { 
                "password": "%s"
                  }""".formatted(password);
        return mockMvc.perform(post("/api/auth/close-account")
                .contentType(MediaType.APPLICATION_JSON)
                .content(validJSON));
    }


    private String createUserAndGetRefreshToken() throws Exception {
        registerUser("test@test.com", "Test123!");
        return extractRefreshToken(loginUser("test@test.com", "Test123!"));
    }

    private String extractRefreshToken(ResultActions rawOldToken) throws Exception {
        MvcResult mvcResultRefresh = rawOldToken
                .andExpect(status().isOk()).andReturn();
        String responseBodyRefresh = mvcResultRefresh.getResponse().getContentAsString();
        return JsonPath.read(responseBodyRefresh, "$.refreshToken");
    }

    private String assignTokenHash(RefreshToken refreshToken) {
        String rawTokenA = tokenGenerator.generateRawToken();
        String hashTokenA = tokenGenerator.getTokenHash(rawTokenA);
        refreshToken.setTokenHashed(hashTokenA);
        return rawTokenA;
    }


    private ResultActions refreshToken(String rawToken) throws Exception {
        String refreshJSON = """
                { "refreshToken": "%s"}""".formatted(rawToken);
        return mockMvc.perform(post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(refreshJSON));
    }

    private ResultActions changePassword(String oldPassword, String newPassword, String token) throws Exception {
        String refreshJSON = """
                { "oldPassword": "%s",
                 "newPassword": "%s"}""".formatted(oldPassword, newPassword);
        return mockMvc.perform(post("/api/auth/change-password")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(refreshJSON));
    }


    private ResultActions registerUser(String email, String password) throws Exception {
        String validJSON = """
                  { "name": "Test",
                "password": "%s",
                "mail": "%s",
                "mobileNumber": "5555555555",
                "birthDate": "2000-01-01"
                  }""".formatted(password, email);
        return mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(validJSON));
    }


    private ResultActions verifyRegister(String rawToken, String password) throws Exception {
        String validJSON = """
                  { 
                "rawToken": "%s",
                "password": "%s"
                  }""".formatted(rawToken, password);
        return mockMvc.perform(post("/api/auth/verify")
                .contentType(MediaType.APPLICATION_JSON)
                .content(validJSON));
    }

    private ResultActions loginUser(String email, String password) throws Exception {
        String validJSON = """
                  {
                "password": "%s",
                "mail": "%s"
                  }""".formatted(password, email);
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(validJSON));
    }

    private ResultActions logoutALLDevices(String mail) throws Exception {

        return mockMvc.perform(post("/api/auth/logout-all-devices")
                .contentType(MediaType.APPLICATION_JSON));
    }

    private ResultActions logout(String token) throws Exception {

        return mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON));
    }

    private UserLoginResponseDTO getLoginResponse(String email, String password) throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        return objectMapper.readValue(loginUser(email, password).andReturn().getResponse().getContentAsString(), UserLoginResponseDTO.class);
    }

    private RefreshToken tokenCreator() {
        RefreshToken oldToken = new RefreshToken();
        oldToken.setEmail("test@test.com");
        oldToken.setExpiresAt(Instant.now().plusMillis(900000L));

        return oldToken;
    }

}
