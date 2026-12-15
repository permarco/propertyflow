package com.pertegato.propertyflow.access.web;

import com.pertegato.propertyflow.access.persistence.StaffAccountStore.Identity;
import com.pertegato.propertyflow.access.service.AccountAdministrationService;
import com.pertegato.propertyflow.access.service.StaffAccountService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StaffNavigationAdviceTest {

    private final AccountAdministrationService administration = mock(AccountAdministrationService.class);
    private final StaffAccountService staff = mock(StaffAccountService.class);
    private final StaffNavigationAdvice advice = new StaffNavigationAdvice(administration, staff, false);

    @Test
    void signedInStaffComesFromTheServerSessionAccount() {
        UUID account = UUID.randomUUID();
        Identity identity = new Identity("Erika Muster", "erika.muster@example.test");
        when(staff.signedInIdentity(account)).thenReturn(Optional.of(identity));
        MockHttpServletRequest request = cookieRequest(account);
        // Manipulierte Parameter bestimmen die angezeigte Identität nicht.
        request.setParameter("signedInStaff", "Mallory");
        request.setParameter("accountId", UUID.randomUUID().toString());

        ExtendedModelMap model = new ExtendedModelMap();
        advice.permissions(request, model);

        assertThat(model.get("signedInStaff")).isEqualTo(identity);
        verify(staff).signedInIdentity(account);
    }

    @Test
    void noAccountDisplayWithoutValidStaffSession() {
        when(staff.signedInIdentity(any())).thenReturn(Optional.empty());

        ExtendedModelMap anonymous = new ExtendedModelMap();
        advice.permissions(new MockHttpServletRequest(), anonymous);
        assertThat(anonymous).doesNotContainKey("signedInStaff");

        // Eine Sitzungs-ID aus der URL gilt nicht als Anmeldung.
        MockHttpServletRequest fromUrl = cookieRequest(UUID.randomUUID());
        fromUrl.setRequestedSessionIdFromCookie(false);
        fromUrl.setRequestedSessionIdFromURL(true);
        ExtendedModelMap urlSession = new ExtendedModelMap();
        advice.permissions(fromUrl, urlSession);
        assertThat(urlSession).doesNotContainKey("signedInStaff");

        // Ein gesperrtes Konto oder ein Konto ohne Mitarbeiterrolle liefert keine Identität.
        ExtendedModelMap revoked = new ExtendedModelMap();
        advice.permissions(cookieRequest(UUID.randomUUID()), revoked);
        assertThat(revoked).doesNotContainKey("signedInStaff");
    }

    private static MockHttpServletRequest cookieRequest(UUID account) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(StaffWebSession.ACCOUNT, account);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/mitarbeiter/faelle");
        request.setSession(session);
        request.setRequestedSessionId(session.getId());
        request.setRequestedSessionIdFromCookie(true);
        return request;
    }
}
