package com.pertegato.propertyflow.access.web;

import com.pertegato.propertyflow.access.persistence.StaffAccountStore.Identity;
import java.util.List;
import java.util.UUID;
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

/** Kontoanzeige im gemeinsamen Mitarbeiterkopf (Screen 02, ÜB-AK-18). */
class StaffHeaderViewTest {

    private static final SpringTemplateEngine TEMPLATES = templateEngine();

    @Test
    void staffPagesShowSignedInNameAndAddressNextToLogout() {
        for (String page : List.of("access/accounts", "access/case-access")) {
            String html = render(page, new Identity("Erika <b>Muster</b>", "erika.muster@example.test"));

            assertThat(html).as(page).contains(
                    "class=\"account-identity\" role=\"group\" aria-label=\"Angemeldetes Konto\"",
                    "<span>Angemeldet als</span>",
                    "<strong>Erika &lt;b&gt;Muster&lt;/b&gt;</strong>",
                    "<span>erika.muster@example.test</span>",
                    "Mitarbeiterbereich",
                    "Abmelden")
                    .doesNotContain("<b>Muster</b>");
            assertThat(html.indexOf("Angemeldet als")).as(page).isLessThan(html.indexOf("Abmelden"));
        }
    }

    @Test
    void noAccountDisplayWithoutSignedInStaff() {
        assertThat(render("access/accounts", null)).doesNotContain("Angemeldet als", "account-identity");
    }

    private static String render(String template, Identity signedIn) {
        MockServletContext servletContext = new MockServletContext();
        MockHttpServletRequest request = new MockHttpServletRequest(servletContext, "GET", "/mitarbeiter/konten");
        JakartaServletWebApplication application = JakartaServletWebApplication.buildApplication(servletContext);
        WebContext context = new WebContext(application.buildExchange(request, new MockHttpServletResponse()));
        context.setVariable("csrf", "test-csrf");
        context.setVariable("operation", UUID.randomUUID());
        context.setVariable("accounts", List.of());
        context.setVariable("signedInStaff", signedIn);
        return TEMPLATES.process(template, context);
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
