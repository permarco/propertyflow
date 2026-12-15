package com.pertegato.propertyflow.access.web;

import com.pertegato.propertyflow.access.contract.TenantAccountAccess;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TenantNavigationAdviceTest {

    private final TenantAccountAccess accounts = mock(TenantAccountAccess.class);
    private final TenantNavigationAdvice advice = new TenantNavigationAdvice(accounts);

    @Test
    void verifiedSessionAccountProvidesAddressAndLogoutToken() {
        UUID account = UUID.randomUUID();
        when(accounts.verifiedEmail(account)).thenReturn(Optional.of("mieter@example.test"));
        MockHttpServletRequest request = cookieRequest(account, "logout-csrf");
        // Fall-Link-Parameter und Formularfelder bestimmen die angezeigte Identität nicht.
        request.setParameter("email", "fremd@example.test");

        ExtendedModelMap model = new ExtendedModelMap();
        advice.tenantAccount(request, model);

        assertThat(model.get("accountEmail")).isEqualTo("mieter@example.test");
        assertThat(model.get("tenantLogoutCsrf")).isEqualTo("logout-csrf");
    }

    @Test
    void noAccountDisplayWithoutVerifiedCookieSession() {
        when(accounts.verifiedEmail(any())).thenReturn(Optional.empty());

        ExtendedModelMap guest = new ExtendedModelMap();
        advice.tenantAccount(new MockHttpServletRequest(), guest);
        assertThat(guest).doesNotContainKeys("accountEmail", "tenantLogoutCsrf");

        ExtendedModelMap unverified = new ExtendedModelMap();
        advice.tenantAccount(cookieRequest(UUID.randomUUID(), "csrf"), unverified);
        assertThat(unverified).doesNotContainKeys("accountEmail", "tenantLogoutCsrf");

        UUID account = UUID.randomUUID();
        when(accounts.verifiedEmail(account)).thenReturn(Optional.of("mieter@example.test"));
        MockHttpServletRequest fromUrl = cookieRequest(account, "csrf");
        fromUrl.setRequestedSessionIdFromCookie(false);
        fromUrl.setRequestedSessionIdFromURL(true);
        ExtendedModelMap urlSession = new ExtendedModelMap();
        advice.tenantAccount(fromUrl, urlSession);
        assertThat(urlSession).doesNotContainKeys("accountEmail", "tenantLogoutCsrf");
    }

    private static MockHttpServletRequest cookieRequest(UUID account, String csrf) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(TenantWebSession.ACCOUNT, account);
        session.setAttribute(StaffWebSession.CSRF, csrf);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/mieter/faelle");
        request.setSession(session);
        request.setRequestedSessionId(session.getId());
        request.setRequestedSessionIdFromCookie(true);
        return request;
    }
}
