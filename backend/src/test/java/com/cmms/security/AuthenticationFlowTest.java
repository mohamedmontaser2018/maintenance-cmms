package com.cmms.security;

import com.cmms.AbstractIntegrationTest;
import com.cmms.dto.auth.LoginRequest;
import com.cmms.dto.auth.LoginResponse;
import com.cmms.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthenticationFlowTest extends AbstractIntegrationTest {

    @Autowired
    private AuthService authService;

    @Test
    void login_withValidSeedCredentials_returnsAccessTokenAndPermissions() {
        LoginResponse response = authService.login(new LoginRequest("admin", "Admin@123"));
        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.refreshToken()).isNotBlank();
        assertThat(response.permissions()).contains("USER_MANAGE", "WORK_ORDER_MANAGE", "ASSET_MANAGE");
    }

    @Test
    void login_technicianAccount_hasSyncPushPermissionOnly() {
        LoginResponse response = authService.login(new LoginRequest("tech1", "Member@123"));
        assertThat(response.permissions()).contains("SYNC_PUSH", "WORK_ORDER_EXECUTE");
        assertThat(response.permissions()).doesNotContain("USER_MANAGE");
    }

    @Test
    void login_withWrongPassword_isRejected() {
        assertThatThrownBy(() -> authService.login(new LoginRequest("admin", "WrongPassword")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void refresh_withValidToken_issuesNewAccessToken() {
        LoginResponse initial = authService.login(new LoginRequest("dispatcher1", "Manager@123"));
        LoginResponse refreshed = authService.refresh(initial.refreshToken());
        assertThat(refreshed.accessToken()).isNotBlank();
        assertThat(refreshed.accessToken()).isNotEqualTo(initial.accessToken());
    }

    @Test
    void refresh_withAlreadyUsedToken_isRejected() {
        LoginResponse initial = authService.login(new LoginRequest("tech2", "Member@123"));
        authService.refresh(initial.refreshToken());
        assertThatThrownBy(() -> authService.refresh(initial.refreshToken()))
                .isInstanceOf(BadCredentialsException.class);
    }
}
