package com.taxcalc.util;

import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Сервіс надсилання email-сповіщень адміністратору у разі критичних збоїв.
 * Налаштування беруться з {@code app.properties}.
 */
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final String  host;
    private final int     port;
    private final String  username;
    private final String  password;
    private final String  adminEmail;
    private final boolean useTls;

    // ── Конструктори ─────────────────────────────────────────────────────────

    /** Конструктор для продакшн-використання — параметри з app.properties. */
    public EmailService() {
        Properties props = loadProperties();
        this.host       = props.getProperty("mail.smtp.host",  "smtp.gmail.com");
        this.port       = Integer.parseInt(props.getProperty("mail.smtp.port", "587"));
        this.username   = props.getProperty("mail.username",   "");
        this.password   = props.getProperty("mail.password",   "");
        this.adminEmail = props.getProperty("mail.admin",      "");
        this.useTls     = Boolean.parseBoolean(
                props.getProperty("mail.smtp.starttls.enable", "true"));
    }

    /**
     * Конструктор з явною ін'єкцією параметрів (TLS вимкнено за замовчуванням).
     * Зручний для тестів із GreenMail, який не підтримує STARTTLS.
     *
     * @param host       SMTP-хост
     * @param port       SMTP-порт
     * @param username   логін відправника
     * @param password   пароль відправника
     * @param adminEmail адреса отримувача
     */
    public EmailService(String host, int port, String username,
                        String password, String adminEmail) {
        this(host, port, username, password, adminEmail, false);
    }

    /**
     * Повний конструктор з явним керуванням TLS.
     *
     * @param host       SMTP-хост
     * @param port       SMTP-порт
     * @param username   логін відправника
     * @param password   пароль відправника
     * @param adminEmail адреса отримувача
     * @param useTls     {@code true} — увімкнути STARTTLS (для Gmail тощо)
     */
    public EmailService(String host, int port, String username,
                        String password, String adminEmail, boolean useTls) {
        this.host       = host;
        this.port       = port;
        this.username   = username;
        this.password   = password;
        this.adminEmail = adminEmail;
        this.useTls     = useTls;
    }

    // ── Публічний API ─────────────────────────────────────────────────────────

    /**
     * Надсилає email адміністратору.
     *
     * @param subject тема листа
     * @param body    тіло листа (plain text)
     */
    public void sendErrorEmail(String subject, String body) {
        if (username.isBlank() || password.isBlank() || adminEmail.isBlank()) {
            log.warn("Email не налаштовано — сповіщення пропущено. (subject: {})", subject);
            return;
        }

        Properties sessionProps = buildSessionProperties();
        Session session = Session.getInstance(sessionProps, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });

        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(username));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(adminEmail));
            message.setSubject(subject);
            message.setText(body);
            Transport.send(message);
            log.info("Email-сповіщення надіслано на {}", adminEmail);
        } catch (MessagingException e) {
            log.error("Не вдалося надіслати email: {}", e.getMessage(), e);
        }
    }

    // ── Приватні ─────────────────────────────────────────────────────────────

    private Properties buildSessionProperties() {
        Properties p = new Properties();
        p.put("mail.smtp.auth",             "true");
        p.put("mail.smtp.starttls.enable",  String.valueOf(useTls));
        p.put("mail.smtp.host",             host);
        p.put("mail.smtp.port",             String.valueOf(port));
        return p;
    }

    private Properties loadProperties() {
        Properties p = new Properties();
        try (InputStream in = getClass().getClassLoader()
                .getResourceAsStream("app.properties")) {
            if (in != null) p.load(in);
        } catch (IOException e) {
            log.warn("Не вдалося завантажити app.properties: {}", e.getMessage());
        }
        return p;
    }
}