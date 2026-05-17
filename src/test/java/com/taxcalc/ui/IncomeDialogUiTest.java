package com.taxcalc.ui;

import com.taxcalc.controller.IncomeDialogController;
import com.taxcalc.model.*;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.assertions.api.Assertions;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class IncomeDialogUITest {

    private IncomeDialogController controller;
    private TaxPayer payer;

    private static final String FX_INCOME_TYPE   = "#cbIncomeType";
    private static final String FX_AMOUNT        = "#tfAmount";
    private static final String FX_DATE          = "#dpDate";
    private static final String FX_DESCRIPTION   = "#tfDescription";
    private static final String FX_KVED          = "#tfKvedCode";
    private static final String FX_PRIMARY_JOB   = "#cbPrimaryEmployment";
    private static final String FX_DONOR_REL     = "#cbDonorRelation";
    private static final String FX_FROM_RELATIVE = "#cbFromRelative";
    private static final String FX_PROPERTY_TYPE = "#cbPropertyType";
    private static final String FX_SALE_NUM      = "#spSaleNumber";
    private static final String FX_VEHICLE_YEAR  = "#spVehicleYear";
    private static final String FX_ENGINE_VOL    = "#spEngineVolume";
    private static final String BTN_SAVE         = "Зберегти";
    private static final String BTN_CANCEL       = "Скасувати";

    @Start
    void start(Stage stage) throws Exception {
        payer = new TaxPayer("Тест Платник Тестович", "3257894522", 0, false, FopGroup.NONE);
        payer.setId(1L);

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fxml/IncomeDialog.fxml"));
        Parent root = loader.load();
        controller = loader.getController();
        controller.setContext(payer, null);
        stage.setScene(new Scene(root));
        stage.show();
    }

    // --- Початковий стан ---

    @Test
    void initialState_isSavedFalse() {
        assertFalse(controller.isSaved());
    }

    @Test
    void initialState_incomeTypeDefaultIsSalary(FxRobot robot) {
        Object value = robot.lookup(FX_INCOME_TYPE).queryComboBox().getValue();
        assertEquals("Зарплата", value);
    }

    @Test
    void initialState_dateIsToday(FxRobot robot) {
        DatePicker dp = robot.lookup(FX_DATE).queryAs(DatePicker.class);
        assertEquals(LocalDate.now(), dp.getValue());
    }

    @Test
    void initialState_amountFieldEmpty(FxRobot robot) {
        Assertions.assertThat(robot.lookup(FX_AMOUNT).queryAs(TextField.class)).hasText("");
    }

    // --- Видимість специфічних полів ---

    @Test
    void selectSalary_primaryEmploymentVisible(FxRobot robot) {
        selectIncomeType(robot, "Зарплата");
        assertTrue(robot.lookup(FX_PRIMARY_JOB).queryAs(CheckBox.class).isVisible());
    }

    @Test
    void selectSalary_donorRelationHidden(FxRobot robot) {
        selectIncomeType(robot, "Зарплата");
        assertFalse(robot.lookup(FX_DONOR_REL).queryComboBox().isVisible());
    }

    @Test
    void selectGift_donorRelationVisible(FxRobot robot) {
        selectIncomeType(robot, "Подарунок");
        assertTrue(robot.lookup(FX_DONOR_REL).queryComboBox().isVisible());
    }

    @Test
    void selectGift_kvedHidden(FxRobot robot) {
        selectIncomeType(robot, "Подарунок");
        assertFalse(robot.lookup(FX_KVED).queryAs(TextField.class).isVisible());
    }

    @Test
    void selectFop_kvedVisible(FxRobot robot) {
        selectIncomeType(robot, "Дохід ФОП");
        assertTrue(robot.lookup(FX_KVED).queryAs(TextField.class).isVisible());
    }

    @Test
    void selectFop_donorRelationHidden(FxRobot robot) {
        selectIncomeType(robot, "Дохід ФОП");
        assertFalse(robot.lookup(FX_DONOR_REL).queryComboBox().isVisible());
    }

    @Test
    void selectForeignTransfer_fromRelativeVisible(FxRobot robot) {
        selectIncomeType(robot, "Переказ з-за кордону");
        assertTrue(robot.lookup(FX_FROM_RELATIVE).queryAs(CheckBox.class).isVisible());
    }

    @Test
    void selectPropertySale_propertyTypeAndSaleNumberVisible(FxRobot robot) {
        selectIncomeType(robot, "Продаж майна");
        assertTrue(robot.lookup(FX_PROPERTY_TYPE).queryComboBox().isVisible());
        assertTrue(robot.lookup(FX_SALE_NUM).queryAs(Spinner.class).isVisible());
    }

    @Test
    void selectVehicleTax_engineVolumeVisible(FxRobot robot) {
        selectIncomeType(robot, "Транспортний податок");
        assertTrue(robot.lookup(FX_ENGINE_VOL).queryAs(Spinner.class).isVisible());
    }

    @Test
    void selectRoyalty_noSpecificFieldsVisible(FxRobot robot) {
        selectIncomeType(robot, "Авторська винагорода");
        assertFalse(robot.lookup(FX_KVED).queryAs(TextField.class).isVisible());
        assertFalse(robot.lookup(FX_DONOR_REL).queryComboBox().isVisible());
        assertFalse(robot.lookup(FX_PRIMARY_JOB).queryAs(CheckBox.class).isVisible());
    }

    @Test
    void selectFinancialAid_noSpecificFieldsVisible(FxRobot robot) {
        selectIncomeType(robot, "Матеріальна допомога");
        assertFalse(robot.lookup(FX_KVED).queryAs(TextField.class).isVisible());
        assertFalse(robot.lookup(FX_DONOR_REL).queryComboBox().isVisible());
    }

    // --- Валідація ---

    @Test
    void saveEmptyAmount_showsWarning(FxRobot robot) {
        robot.clickOn(BTN_SAVE);
        robot.clickOn("OK");
        assertFalse(controller.isSaved());
    }

    @Test
    void saveNegativeAmount_showsWarning(FxRobot robot) {
        robot.clickOn(FX_AMOUNT).write("-500");
        robot.clickOn(BTN_SAVE);
        robot.clickOn("OK");
        assertFalse(controller.isSaved());
    }

    @Test
    void saveNonNumericAmount_showsWarning(FxRobot robot) {
        robot.clickOn(FX_AMOUNT).write("abc");
        robot.clickOn(BTN_SAVE);
        robot.clickOn("OK");
        assertFalse(controller.isSaved());
    }

    @Test
    void saveFutureDate_showsWarning(FxRobot robot) {
        robot.clickOn(FX_AMOUNT).write("10000");
        DatePicker dp = robot.lookup(FX_DATE).queryAs(DatePicker.class);
        robot.interact(() -> dp.setValue(LocalDate.now().plusDays(1)));
        robot.clickOn(BTN_SAVE);
        robot.clickOn("OK");
        assertFalse(controller.isSaved());
    }

    @Test
    void saveFopWithEmptyKved_showsWarning(FxRobot robot) {
        selectIncomeType(robot, "Дохід ФОП");
        robot.clickOn(FX_AMOUNT).write("50000");
        robot.clickOn(BTN_SAVE);
        robot.clickOn("OK");
        assertFalse(controller.isSaved());
    }

    @Test
    void saveFopWithInvalidKvedFormat_showsWarning(FxRobot robot) {
        selectIncomeType(robot, "Дохід ФОП");
        robot.clickOn(FX_AMOUNT).write("50000");
        robot.clickOn(FX_KVED).write("ABCD");
        robot.clickOn(BTN_SAVE);
        robot.clickOn("OK");
        assertFalse(controller.isSaved());
    }

    @Test
    void saveFopWithForbiddenKved_warnButSaves(FxRobot robot) {
        selectIncomeType(robot, "Дохід ФОП");
        robot.clickOn(FX_AMOUNT).write("100000");
        robot.clickOn(FX_KVED).write("64.19");
        robot.clickOn(BTN_SAVE);
        robot.clickOn("OK"); // закрити попередження про заборонений КВЕД

        assertTrue(controller.isSaved());
        assertInstanceOf(FopIncome.class, controller.getIncome());
    }

    @Test
    void saveFopWithAllowedKved_savesSuccessfully(FxRobot robot) {
        selectIncomeType(robot, "Дохід ФОП");
        robot.clickOn(FX_AMOUNT).write("100000");
        robot.clickOn(FX_KVED).write("62.01");
        robot.clickOn(BTN_SAVE);

        assertTrue(controller.isSaved());
        assertEquals("62.01", ((FopIncome) controller.getIncome()).getKvedCode());
    }

    // --- Збереження всіх типів доходів ---

    @Test
    void saveSalary_primaryEmploymentTrue(FxRobot robot) {
        selectIncomeType(robot, "Зарплата");
        robot.clickOn(FX_AMOUNT).write("80000");
        robot.clickOn(FX_PRIMARY_JOB);
        robot.clickOn(BTN_SAVE);

        assertTrue(controller.isSaved());
        SalaryIncome inc = (SalaryIncome) controller.getIncome();
        assertEquals(80_000, inc.getAmount(), 0.01);
        assertTrue(inc.isPrimaryEmployment());
    }

    @Test
    void saveSalary_secondaryEmployment_flagFalse(FxRobot robot) {
        selectIncomeType(robot, "Зарплата");
        robot.clickOn(FX_AMOUNT).write("20000");
        robot.clickOn(BTN_SAVE);

        assertFalse(((SalaryIncome) controller.getIncome()).isPrimaryEmployment());
    }

    @Test
    void saveRoyalty_returnsRoyaltyIncome(FxRobot robot) {
        selectIncomeType(robot, "Авторська винагорода");
        robot.clickOn(FX_AMOUNT).write("30000");
        robot.clickOn(BTN_SAVE);

        assertTrue(controller.isSaved());
        assertInstanceOf(RoyaltyIncome.class, controller.getIncome());
        assertEquals(30_000, controller.getIncome().getAmount(), 0.01);
    }

    @Test
    void saveFinancialAid_returnsFinancialAidIncome(FxRobot robot) {
        selectIncomeType(robot, "Матеріальна допомога");
        robot.clickOn(FX_AMOUNT).write("5000");
        robot.clickOn(BTN_SAVE);

        assertTrue(controller.isSaved());
        assertInstanceOf(FinancialAidIncome.class, controller.getIncome());
    }

    @Test
    @SuppressWarnings("unchecked")
    void saveGift_legalEntity_correctRelation(FxRobot robot) {
        selectIncomeType(robot, "Подарунок");
        robot.clickOn(FX_AMOUNT).write("15000");
        ComboBox<Object> donorRel = robot.lookup(FX_DONOR_REL).queryComboBox();
        robot.interact(() -> donorRel.getSelectionModel().select("Юридична особа / нерезидент"));
        robot.clickOn(BTN_SAVE);

        GiftIncome inc = (GiftIncome) controller.getIncome();
        assertEquals(GiftIncome.DonorRelation.LEGAL_ENTITY_OR_NON_RESIDENT, inc.getDonorRelation());
    }

    @Test
    @SuppressWarnings("unchecked")
    void saveGift_firstDegreeRelative_zeroTax(FxRobot robot) {
        selectIncomeType(robot, "Подарунок");
        robot.clickOn(FX_AMOUNT).write("50000");
        ComboBox<Object> donorRel = robot.lookup(FX_DONOR_REL).queryComboBox();
        robot.interact(() -> donorRel.getSelectionModel().select("Родич 1-го ступеня"));
        robot.clickOn(BTN_SAVE);

        GiftIncome inc = (GiftIncome) controller.getIncome();
        assertEquals(0.0, inc.calculateTax(payer), 0.01);
    }

    @Test
    void saveForeignTransfer_fromRelative_flagTrue(FxRobot robot) {
        selectIncomeType(robot, "Переказ з-за кордону");
        robot.clickOn(FX_AMOUNT).write("40000");
        robot.clickOn(FX_FROM_RELATIVE);
        robot.clickOn(BTN_SAVE);

        assertTrue(((ForeignTransferIncome) controller.getIncome()).isFromFirstDegreeRelative());
    }

    @Test
    @SuppressWarnings("unchecked")
    void savePropertySale_firstSale_zeroTax(FxRobot robot) {
        selectIncomeType(robot, "Продаж майна");
        robot.clickOn(FX_AMOUNT).write("500000");

        Spinner<Integer> saleNum = (Spinner<Integer>) robot.lookup(FX_SALE_NUM).queryAs(Spinner.class);
        robot.interact(() -> saleNum.getValueFactory().setValue(1));

        ComboBox<Object> propType = robot.lookup(FX_PROPERTY_TYPE).queryComboBox();
        robot.interact(() -> propType.getSelectionModel().select("Нерухомість"));

        robot.clickOn(BTN_SAVE);

        PropertySaleIncome inc = (PropertySaleIncome) controller.getIncome();
        assertEquals(0.0, inc.calculateTax(payer), 0.01);
    }

    @Test
    @SuppressWarnings("unchecked")
    void savePropertySale_secondSale_nonZeroTax(FxRobot robot) {
        selectIncomeType(robot, "Продаж майна");
        robot.clickOn(FX_AMOUNT).write("200000");

        Spinner<Integer> saleNum = (Spinner<Integer>) robot.lookup(FX_SALE_NUM).queryAs(Spinner.class);
        robot.interact(() -> saleNum.getValueFactory().setValue(2));

        robot.clickOn(BTN_SAVE);

        PropertySaleIncome inc = (PropertySaleIncome) controller.getIncome();
        assertTrue(inc.calculateTax(payer) > 0);
    }

    @Test
    @SuppressWarnings("unchecked")
    void saveVehicleTax_createsVehicleTaxObject(FxRobot robot) {
        selectIncomeType(robot, "Транспортний податок");

        // ВАЖЛИВО: для VehicleTax сума читається з tfAmount перед побудовою об'єкта.
        // Валідація вимагає val >= 0, тому вводимо 25000 (фіксований розмір податку),
        // хоча фактична сума буде перелічена через getAmount() у VehicleTax.
        robot.clickOn(FX_AMOUNT).write("25000");

        int currentYear = LocalDate.now().getYear();
        Spinner<Integer> yearSp = (Spinner<Integer>) robot.lookup(FX_VEHICLE_YEAR).queryAs(Spinner.class);
        Spinner<Integer> volSp  = (Spinner<Integer>) robot.lookup(FX_ENGINE_VOL).queryAs(Spinner.class);
        robot.interact(() -> {
            yearSp.getValueFactory().setValue(currentYear - 2); // вік 2 роки → підпадає під податок
            volSp.getValueFactory().setValue(3500);              // > 3000 см³ → підпадає під податок
        });

        robot.clickOn(BTN_SAVE);

        assertTrue(controller.isSaved());
        assertInstanceOf(VehicleTax.class, controller.getIncome());
        VehicleTax vt = (VehicleTax) controller.getIncome();
        assertTrue(vt.isSubjectToTax());
        assertEquals(25_000.0, vt.calculateTax(payer), 0.01);
    }

    // --- Кнопка «Скасувати» ---

    @Test
    void cancelButton_isSavedFalse(FxRobot robot) {
        robot.clickOn(FX_AMOUNT).write("10000");
        robot.clickOn(BTN_CANCEL);

        assertFalse(controller.isSaved());
    }

    @Test
    void cancelButton_incomeIsNull(FxRobot robot) {
        robot.clickOn(FX_AMOUNT).write("10000");
        robot.clickOn(BTN_CANCEL);

        assertNull(controller.getIncome());
    }

    // --- Редагування існуючого доходу ---

    @Test
    void editExistingSalary_amountAndFlagPrePopulated(FxRobot robot) {
        SalaryIncome existing = new SalaryIncome(
                60_000, LocalDate.now().minusDays(5), "Тест ЗП", true);
        robot.interact(() -> controller.setContext(payer, existing));

        Assertions.assertThat(robot.lookup(FX_AMOUNT).queryAs(TextField.class))
                .hasText("60000.0");
        assertTrue(robot.lookup(FX_PRIMARY_JOB).queryAs(CheckBox.class).isSelected());
    }

    @Test
    void editExistingFop_kvedPrePopulated(FxRobot robot) {
        FopIncome existing = new FopIncome(
                120_000, LocalDate.now().minusDays(10), "Тест ФОП", "62.01");
        robot.interact(() -> controller.setContext(payer, existing));

        Assertions.assertThat(robot.lookup(FX_KVED).queryAs(TextField.class))
                .hasText("62.01");
    }

    @Test
    void editExistingIncome_savePreservesId(FxRobot robot) {
        SalaryIncome existing = new SalaryIncome(50_000, LocalDate.now(), "ЗП", false);
        existing.setId(99L);
        robot.interact(() -> controller.setContext(payer, existing));

        // Виділяємо весь текст і замінюємо нове значення
        robot.clickOn(FX_AMOUNT).eraseText(999).write("55000");
        robot.clickOn(BTN_SAVE);

        assertEquals(99L, controller.getIncome().getId());
        assertEquals(55_000, controller.getIncome().getAmount(), 0.01);
    }

    // --- Опис ---

    @Test
    void saveWithDescription_descriptionStored(FxRobot robot) {
        robot.clickOn(FX_AMOUNT).write("10000");
        robot.clickOn(FX_DESCRIPTION).write("Щомісячна зарплата за лютий");
        robot.clickOn(BTN_SAVE);

        assertEquals("Щомісячна зарплата за лютий", controller.getIncome().getDescription());
    }

    @Test
    void saveWithoutDescription_descriptionBlankOrNull(FxRobot robot) {
        robot.clickOn(FX_AMOUNT).write("10000");
        robot.clickOn(BTN_SAVE);

        String desc = controller.getIncome().getDescription();
        assertTrue(desc == null || desc.isBlank());
    }

    // --- Утиліта ---

    @SuppressWarnings("unchecked")
    private void selectIncomeType(FxRobot robot, String type) {
        ComboBox<Object> cb = robot.lookup(FX_INCOME_TYPE).queryComboBox();
        robot.interact(() -> cb.getSelectionModel().select(type));
    }
}