package com.pertegato.propertyflow.access.web;

import com.pertegato.propertyflow.access.contract.TenantAccountAccess;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Kontoanzeige und Abmeldung im Mieterkopf (Spezifikation «Kontoanzeige», Screen 01 AK-30).
 * Die Adresse stammt ausschliesslich aus dem serverseitigen Sitzungskontext, nie aus Fall-Link oder Falldaten.
 */
@ControllerAdvice(basePackages = {"com.pertegato.propertyflow.intake.controller",
        "com.pertegato.propertyflow.caseprocessing.controller", "com.pertegato.propertyflow.access.oauth"})
@Profile("propertyflow-backend")
public class TenantNavigationAdvice {
    private final TenantAccountAccess accounts;

    public TenantNavigationAdvice(TenantAccountAccess accounts) {
        this.accounts = accounts;
    }

    @ModelAttribute
    void tenantAccount(HttpServletRequest request, Model model) {
        UUID account = TenantWebSession.account(request);
        if (account == null) {
            return;
        }
        accounts.verifiedEmail(account).ifPresent(email -> {
            model.addAttribute("accountEmail", email);
            HttpSession session = StaffWebSession.cookieSession(request);
            if (session != null && session.getAttribute(StaffWebSession.CSRF) instanceof String csrf) {
                model.addAttribute("tenantLogoutCsrf", csrf);
            }
        });
    }
}
