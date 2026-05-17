package com.taxcalc.util;

import com.icegreen.greenmail.configuration.GreenMailConfiguration;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetupTest;
import jakarta.mail.BodyPart;
import jakarta.mail.Multipart;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тести EmailService з використанням GreenMail —
 * вбудованого SMTP-сервера що перехоплює листи всередині JVM.
 * Жоден лист не потрапляє до реальної пошти.
 */
class EmailServiceTest {

    /**
     * GreenMail слухає на тестовому SMTP-порту (3025).
     * withPerMethodLifecycle(true) — поштова скринька очищується перед кожним тестом,
     * тому листи з попередніх тестів не впливають на поточний.
     */
    @RegisterExtension
    static GreenMailExtension greenMail = new GreenMailExtension(ServerSetupTest.SMTP)
            .withConfiguration(
                    GreenMailConfiguration.aConfig()
                            .withUser("sender@test.com", "test-password")
            )
            .withPerMethodLifecycle(true); // ← було false: скринька не очищувалась між тестами

    /**
     * Будує EmailService що вказує на локальний GreenMail замість реального SMTP.
     * TLS не передається — GreenMail його не підтримує на тестовому порту.
     */
    private EmailService buildService() {
        return new EmailService(
                "localhost",
                ServerSetupTest.SMTP.getPort(),   // 3025
                "sender@test.com",
                "test-password",
                "admin@test.com"
                // useTls = false за замовчуванням
        );
    }

    // ── Допоміжний метод читання тіла ────────────────────────────────────────

    /**
     * Витягує plain-text тіло листа незалежно від того, чи воно є
     * простим рядком, чи загорнуте в Multipart-контейнер.
     */
    private String extractBody(MimeMessage msg) throws Exception {
        Object content = msg.getContent();
        if (content instanceof String s) {
            return s;
        }
        if (content instanceof Multipart mp) {
            for (int i = 0; i < mp.getCount(); i++) {
                BodyPart part = mp.getBodyPart(i);
                if (part.isMimeType("text/plain")) {
                    return (String) part.getContent();
                }
            }
        }
        return "";
    }

    // ── Основний сценарій ─────────────────────────────────────────────────────

    @Test
    void sendErrorEmail_validConfig_emailDelivered() throws Exception {
        EmailService service = buildService();
        service.sendErrorEmail("Тест: критична помилка", "Деталі помилки: NullPointerException у рядку 42");

        // GreenMail перехопив лист — перевіряємо
        MimeMessage[] received = greenMail.getReceivedMessages();
        assertEquals(1, received.length, "Очікувався рівно 1 лист");
    }

    @Test
    void sendErrorEmail_correctSubject() throws Exception {
        buildService().sendErrorEmail("Помилка БД", "Текст помилки");

        MimeMessage msg = greenMail.getReceivedMessages()[0];
        assertEquals("Помилка БД", msg.getSubject());
    }

    @Test
    void sendErrorEmail_correctBody() throws Exception {
        buildService().sendErrorEmail("Тема", "Тіло повідомлення про помилку");

        MimeMessage msg = greenMail.getReceivedMessages()[0];
        String body = extractBody(msg); // ← було: (String) msg.getContent()
        assertTrue(body.contains("Тіло повідомлення про помилку"),
                "Тіло листа не містить очікуваного тексту");
    }

    @Test
    void sendErrorEmail_correctRecipient() throws Exception {
        buildService().sendErrorEmail("Тема", "Тіло");

        MimeMessage msg = greenMail.getReceivedMessages()[0];
        String to = msg.getAllRecipients()[0].toString();
        assertTrue(to.contains("admin@test.com"),
                "Отримувач не відповідає adminEmail: " + to);
    }

    @Test
    void sendErrorEmail_correctSender() throws Exception {
        buildService().sendErrorEmail("Тема", "Тіло");

        MimeMessage msg = greenMail.getReceivedMessages()[0];
        String from = msg.getFrom()[0].toString();
        assertTrue(from.contains("sender@test.com"),
                "Відправник не відповідає username: " + from);
    }

    // ── Граничні випадки ──────────────────────────────────────────────────────

    @Test
    void sendErrorEmail_emptyUsername_skipsWithoutException() {
        // Якщо username порожній — лист не надсилається, але й виняток не кидається
        EmailService service = new EmailService(
                "localhost", ServerSetupTest.SMTP.getPort(),
                "",              // порожній username
                "pass",
                "admin@test.com"
        );
        assertDoesNotThrow(() -> service.sendErrorEmail("Тема", "Тіло"));
        assertEquals(0, greenMail.getReceivedMessages().length,
                "Листів не повинно бути надіслано при порожньому username");
    }

    @Test
    void sendErrorEmail_emptyPassword_skipsWithoutException() {
        EmailService service = new EmailService(
                "localhost", ServerSetupTest.SMTP.getPort(),
                "sender@test.com",
                "",              // порожній пароль
                "admin@test.com"
        );
        assertDoesNotThrow(() -> service.sendErrorEmail("Тема", "Тіло"));
        assertEquals(0, greenMail.getReceivedMessages().length);
    }

    @Test
    void sendErrorEmail_emptyAdminEmail_skipsWithoutException() {
        EmailService service = new EmailService(
                "localhost", ServerSetupTest.SMTP.getPort(),
                "sender@test.com",
                "pass",
                ""               // порожній adminEmail
        );
        assertDoesNotThrow(() -> service.sendErrorEmail("Тема", "Тіло"));
        assertEquals(0, greenMail.getReceivedMessages().length);
    }

    @Test
    void sendErrorEmail_multipleCalls_allDelivered() throws Exception {
        EmailService service = buildService();
        service.sendErrorEmail("Помилка 1", "Перше повідомлення");
        service.sendErrorEmail("Помилка 2", "Друге повідомлення");
        service.sendErrorEmail("Помилка 3", "Третє повідомлення");

        assertEquals(3, greenMail.getReceivedMessages().length,
                "Всі три листи повинні бути надіслані");
    }

    @Test
    void sendErrorEmail_longBody_deliveredCorrectly() throws Exception {
        String longBody = "Помилка: ".repeat(500);
        buildService().sendErrorEmail("Довге тіло", longBody);

        MimeMessage msg = greenMail.getReceivedMessages()[0];
        String received = extractBody(msg); // ← було: (String) msg.getContent()
        assertTrue(received.contains("Помилка:"));
    }
}