package com.pertegato.propertyflow.access.web;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;

import static org.assertj.core.api.Assertions.assertThat;

/** Kontoanzeige im Mieterkopf (Screen 01 AK-30, Screen 04). */
class TenantHeaderViewTest {

    private static final SpringTemplateEngine TEMPLATES = templateEngine();

    @Test
    void signedInTenantSeesOwnAddressAndExactlyOneLogoutInTheHeader() {
        String html = render("mieter<b>@example.test", "logout-csrf");

        assertThat(html).contains(
                "class=\"account-identity\" role=\"group\" aria-label=\"Angemeldetes Konto\"",
                "<span>Angemeldet als</span>",
                "<strong>mieter&lt;b&gt;@example.test</strong>",
                "name=\"csrf\" value=\"logout-csrf\"",
                ">Meine Fälle</a>")
                .doesNotContain("<b>@example", "Mieterkonto eröffnen");
        assertThat(html.split("Abmelden", -1)).hasSize(2);
        assertThat(html.indexOf("Abmelden")).isLessThan(html.indexOf("<main"));
    }

    @Test
    void guestSeesRegistrationButNoAccountOrLogout() {
        String html = render("", null);

        assertThat(html).contains(">Meine Fälle</a>", "Mieterkonto eröffnen")
                .doesNotContain("Angemeldet als", "account-identity", "Abmelden");
    }

    private static String render(String accountEmail, String logoutCsrf) {
        MockServletContext servletContext = new MockServletContext();
        MockHttpServletRequest request = new MockHttpServletRequest(servletContext, "GET", "/mieter/faelle");
        JakartaServletWebApplication application = JakartaServletWebApplication.buildApplication(servletContext);
        WebContext context = new WebContext(application.buildExchange(request, new MockHttpServletResponse()));
        context.setVariable("accountEmail", accountEmail);
        context.setVariable("tenantLogoutCsrf", logoutCsrf);
        context.setVariable("cases", List.of());
        context.setVariable("csrf", "page-csrf");
        context.setVariable("connectedAppsAvailable", false);
        return TEMPLATES.process("tenant/account-cases", context);
    }

    private static SpringTemplateEngine templateEngine() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");
        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
        return engine;
    }
}
