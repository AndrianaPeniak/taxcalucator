package com.taxcalc.main;

import com.taxcalc.repository.DatabaseConfig;
import com.taxcalc.util.AppLogger;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Точка входу в JavaFX-застосунок «Калькулятор податків фізичної особи».
 */
public class TaxCalculatorApp extends Application {

    private static final AppLogger logger = AppLogger.getInstance();

    @Override
    public void init() {
        logger.info("Ініціалізація застосунку...");
        DatabaseConfig.getInstance().initializeDatabase();
    }

    @Override
    public void start(Stage primaryStage) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/MainView.fxml"));
            BorderPane root = loader.load();
            Scene scene = new Scene(root, 1200, 750);
            scene.getStylesheets().add(
                    getClass().getResource("/css/styles.css").toExternalForm());

            primaryStage.setTitle("Калькулятор податків фізичної особи — Україна");
            primaryStage.setScene(scene);
            primaryStage.setMinWidth(900);
            primaryStage.setMinHeight(600);
            primaryStage.show();
            logger.info("Головне вікно відкрито.");
        } catch (IOException e) {
            logger.error("Не вдалося завантажити головний вигляд: " + e.getMessage(), e);
        }
    }

    @Override
    public void stop() {
        logger.info("Застосунок завершує роботу.");
        DatabaseConfig.getInstance().closeConnection();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
