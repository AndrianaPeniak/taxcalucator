package com.taxcalc.ui;

import com.taxcalc.controller.PayerDialogController;
import com.taxcalc.model.FopGroup;
import com.taxcalc.model.TaxPayer;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import static org.junit.jupiter.api.Assertions.*;
import static org.testfx.api.FxAssert.verifyThat;
import static org.testfx.matcher.control.TextInputControlMatchers.hasText;

@ExtendWith(ApplicationExtension.class)
class PayerDialogUITest {

    private PayerDialogController controller;

    @Start
    void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fxml/PayerDialog.fxml"));
        Parent root = loader.load();
        controller = loader.getController();
        stage.setScene(new Scene(root));
        stage.show();
    }

    // --- Ініціальний стан ---

    @Test
    void initialState_fieldsAreEmpty(FxRobot robot) {
        verifyThat("#tfFullName", hasText(""));
        verifyThat("#tfTaxId",    hasText(""));
    }

    @Test
    void initialState_fopGroupDefaultNone(FxRobot robot) {
        ComboBox<FopGroup> cb = robot.lookup("#cbFopGroup").queryComboBox();
        assertEquals(FopGroup.NONE, cb.getValue());
    }

    @Test
    void initialState_childrenCountIsZero(FxRobot robot) {
        Spinner<?> spinner = robot.lookup("#spChildrenCount").queryAs(Spinner.class);
        assertEquals(0, spinner.getValue());
    }

    @Test
    void initialState_exemptUnchecked(FxRobot robot) {
        CheckBox cb = robot.lookup("#cbExempt").queryAs(CheckBox.class);
        assertFalse(cb.isSelected());
    }

    // --- Заповнення форми ---

    @Test
    void fillValidPayer_saveSucceeds(FxRobot robot) {
        robot.clickOn("#tfFullName").write("Іванченко Олег Миколайович");
        robot.clickOn("#tfTaxId").write("1234567890");
        robot.clickOn("Зберегти");

        assertTrue(controller.isSaved());
        TaxPayer payer = controller.getPayer();
        assertEquals("Іванченко Олег Миколайович", payer.getFullName());
        assertEquals("1234567890", payer.getTaxId());
    }

    @Test
    void fillPayer_withChildren_savedCorrectly(FxRobot robot) {
        robot.clickOn("#tfFullName").write("Коваль Марія Іванівна");
        robot.clickOn("#tfTaxId").write("9876543210");
        robot.clickOn("#spChildrenCount .increment-arrow-button");
        robot.clickOn("#spChildrenCount .increment-arrow-button");
        robot.clickOn("Зберегти");

        assertTrue(controller.isSaved());
        assertEquals(2, controller.getPayer().getChildrenCount());
    }

    @Test
    void fillPayer_exemptChecked_savedCorrectly(FxRobot robot) {
        robot.clickOn("#tfFullName").write("Бойко Тетяна Василівна");
        robot.clickOn("#tfTaxId").write("1112223334");
        robot.clickOn("#cbExempt");
        robot.clickOn("Зберегти");

        assertTrue(controller.isSaved());
        assertTrue(controller.getPayer().isExempt());
    }

    @Test
    void fillPayer_fopGroup3_savedCorrectly(FxRobot robot) {
        robot.clickOn("#tfFullName").write("Мельник Андрій Сергійович");
        robot.clickOn("#tfTaxId").write("5556667778");
        robot.clickOn("#cbFopGroup");
        robot.clickOn("3-я група ФОП");
        robot.clickOn("Зберегти");

        assertTrue(controller.isSaved());
        assertEquals(FopGroup.GROUP_3, controller.getPayer().getFopGroup());
    }

    // --- Редагування існуючого платника ---

    @Test
    void editExistingPayer_fieldsPrePopulated(FxRobot robot) {
        TaxPayer existing = new TaxPayer(
                "Шевченко Іван Петрович", "4445556667", 1, false, FopGroup.GROUP_2);
        existing.setId(5L);
        robot.interact(() -> controller.setPayer(existing));

        verifyThat("#tfFullName", hasText("Шевченко Іван Петрович"));
        verifyThat("#tfTaxId",    hasText("4445556667"));
        Spinner<?> spinner = robot.lookup("#spChildrenCount").queryAs(Spinner.class);
        assertEquals(1, spinner.getValue());
        ComboBox<FopGroup> cb = robot.lookup("#cbFopGroup").queryComboBox();
        assertEquals(FopGroup.GROUP_2, cb.getValue());
    }

    @Test
    void editExistingPayer_changeName_saveUpdates(FxRobot robot) {
        TaxPayer existing = new TaxPayer(
                "Старе Прізвище Батькович", "1239874560", 0, false, FopGroup.NONE);
        existing.setId(7L);
        robot.interact(() -> controller.setPayer(existing));

        // tripleClickOn виділяє весь текст у полі, потім write() замінює його
        robot.clickOn("#tfFullName").eraseText(999).write("Нове Прізвище Іванович");
        robot.clickOn("Зберегти");

        assertTrue(controller.isSaved());
        assertEquals("Нове Прізвище Іванович", controller.getPayer().getFullName());
    }

    // --- Валідація: порожні поля ---

    @Test
    void saveWithEmptyFullName_showsWarning(FxRobot robot) {
        robot.clickOn("#tfTaxId").write("1234567890");
        robot.clickOn("Зберегти");

        assertFalse(controller.isSaved());
        robot.clickOn("OK");
    }

    @Test
    void saveWithEmptyTaxId_showsWarning(FxRobot robot) {
        robot.clickOn("#tfFullName").write("Петров Андрій Олексійович");
        robot.clickOn("Зберегти");

        assertFalse(controller.isSaved());
        robot.clickOn("OK");
    }

    // --- Валідація: формат ПІБ ---

    @Test
    void saveWithTwoWordName_showsWarning(FxRobot robot) {
        robot.clickOn("#tfFullName").write("Петров Андрій");
        robot.clickOn("#tfTaxId").write("1234567890");
        robot.clickOn("Зберегти");

        assertFalse(controller.isSaved());
        robot.clickOn("OK");
    }

    @Test
    void saveWithLatinName_showsWarning(FxRobot robot) {
        robot.clickOn("#tfFullName").write("Ivan Petrov Mykolajovych");
        robot.clickOn("#tfTaxId").write("1234567890");
        robot.clickOn("Зберегти");

        assertFalse(controller.isSaved());
        robot.clickOn("OK");
    }

    // --- Валідація: формат ІПН ---

    @Test
    void saveWithNineDigitTaxId_showsWarning(FxRobot robot) {
        robot.clickOn("#tfFullName").write("Сидоренко Олена Михайлівна");
        robot.clickOn("#tfTaxId").write("123456789");
        robot.clickOn("Зберегти");

        assertFalse(controller.isSaved());
        robot.clickOn("OK");
    }

    @Test
    void saveWithLettersInTaxId_showsWarning(FxRobot robot) {
        robot.clickOn("#tfFullName").write("Гончар Степан Федорович");
        robot.clickOn("#tfTaxId").write("12AB567890");
        robot.clickOn("Зберегти");

        assertFalse(controller.isSaved());
        robot.clickOn("OK");
    }

    // --- Кнопка Скасувати ---

    @Test
    void cancelButton_notSaved(FxRobot robot) {
        robot.clickOn("#tfFullName").write("Будь Яке Імя");
        robot.clickOn("#tfTaxId").write("1234567890");
        robot.clickOn("Скасувати");

        assertFalse(controller.isSaved());
        assertNull(controller.getPayer());
    }

    // --- Граничні випадки ---

    @Test
    void saveWithHyphenatedName_succeeds(FxRobot robot) {
        robot.clickOn("#tfFullName").write("Котляр-Бондаренко Надія Іванівна");
        robot.clickOn("#tfTaxId").write("9001230019");
        robot.clickOn("Зберегти");

        assertTrue(controller.isSaved());
    }

    @Test
    void saveWithMaxChildren_succeeds(FxRobot robot) {
        robot.clickOn("#tfFullName").write("Романченко Богдан Анатолійович");
        robot.clickOn("#tfTaxId").write("1122334455");

        Spinner<Integer> spinner = robot.lookup("#spChildrenCount").queryAs(Spinner.class);
        robot.interact(() -> spinner.getValueFactory().setValue(10));

        robot.clickOn("Зберегти");

        assertTrue(controller.isSaved());
        assertEquals(10, controller.getPayer().getChildrenCount());
    }
}