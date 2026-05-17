module com.taxcalc {
    // JavaFX
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.base;
    requires javafx.graphics;

    // SQLite
    requires org.xerial.sqlitejdbc;

    // Logging
    requires org.slf4j;
    requires ch.qos.logback.classic;
    requires ch.qos.logback.core;

    // Email
    requires jakarta.mail;

    // Java SE modules needed explicitly in modular context
    requires java.sql;

    // Відкриваємо пакети контролерів для JavaFX FXML (рефлексія)
    opens com.taxcalc.controller to javafx.fxml, javafx.graphics;
    opens com.taxcalc.main       to javafx.graphics, javafx.fxml;

    // Відкриваємо моделі для JavaFX PropertyValueFactory
    opens com.taxcalc.model      to javafx.base;

    // Експортуємо публічне API
    exports com.taxcalc.main;
    exports com.taxcalc.model;
    exports com.taxcalc.service;
    exports com.taxcalc.repository;
    exports com.taxcalc.util;
    exports com.taxcalc.exception;
    exports com.taxcalc.controller;
}
