package com.taxcalc.ui;

import com.taxcalc.controller.MainController;
import com.taxcalc.model.*;
import com.taxcalc.repository.IncomeRepository;
import com.taxcalc.repository.TaxPayerRepository;
import com.taxcalc.service.*;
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

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.testfx.api.FxAssert.verifyThat;
import static org.testfx.matcher.control.LabeledMatchers.hasText;

/**
 * TestFX UI-тести для головного вікна (MainView.fxml).
 *
 * ВАЖЛИВО: @Mock-поля Mockito null у @Start, бо FX Application Thread
 * запускається ДО того, як MockitoExtension ініціалізує моки.
 * Тому репозиторії ініціалізуємо вручну через Mockito.mock() у полях класу.
 */
@ExtendWith(ApplicationExtension.class)
class MainViewUITest {

    // Ініціалізуємо вручну — не через @Mock, щоб були готові у @Start
    private final TaxPayerRepository payerRepo = mock(TaxPayerRepository.class);
    private final IncomeRepository   incomeRepo = mock(IncomeRepository.class);

    private TaxPayerService service;

    private TaxPayer  payer1;
    private TaxPayer  payer2;
    private SalaryIncome salary;
    private RoyaltyIncome royalty;

    @Start
    void start(Stage stage) throws Exception {
        payer1 = new TaxPayer("Іваненко Олег Миколайович", "1111111111", 0, false, FopGroup.NONE);
        payer1.setId(1L);
        payer2 = new TaxPayer("Коваленко Ганна Петрівна", "2222222222", 1, false, FopGroup.GROUP_2);
        payer2.setId(2L);

        salary = new SalaryIncome(60_000, LocalDate.now(), "Зарплата офіс", true);
        salary.setId(1L); salary.setPayerId(1L);
        royalty = new RoyaltyIncome(10_000, LocalDate.now(), "Роялті книга");
        royalty.setId(2L); royalty.setPayerId(1L);

        service = new TaxPayerService(
                payerRepo, incomeRepo,
                new TaxCalculatorService(), new TaxFilterAndSortService());

        when(payerRepo.findAll()).thenReturn(List.of(payer1, payer2));

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fxml/MainView.fxml"));
        Parent root = loader.load();
        MainController controller = loader.getController();

        // Ін'єкція мок-сервісу через рефлексію
        var serviceField = MainController.class.getDeclaredField("service");
        serviceField.setAccessible(true);
        serviceField.set(controller, service);

        var loadPayersMethod = MainController.class.getDeclaredMethod("loadPayers");
        loadPayersMethod.setAccessible(true);
        loadPayersMethod.invoke(controller);

        stage.setScene(new Scene(root, 1100, 750));
        stage.show();
    }

    // --- Список платників ---

    @Test
    void payerList_showsAllPayers(FxRobot robot) {
        ListView<?> listView = robot.lookup("#payerListView").queryListView();
        assertEquals(2, listView.getItems().size());
    }

    @Test
    void payerList_containsBothPayers(FxRobot robot) {
        ListView<?> listView = robot.lookup("#payerListView").queryListView();
        String item0 = listView.getItems().get(0).toString();
        String item1 = listView.getItems().get(1).toString();
        assertTrue(item0.contains("1111111111") || item1.contains("1111111111"));
        assertTrue(item0.contains("2222222222") || item1.contains("2222222222"));
    }

    // --- Вибір платника та розрахунок ---

    @Test
    void selectPayer_withIncomes_tablePopulated(FxRobot robot) {
        when(payerRepo.findById(1L)).thenReturn(Optional.of(payer1));
        when(incomeRepo.findAllByPayerId(1L)).thenReturn(List.of(salary, royalty));

        robot.clickOn("Іваненко Олег Миколайович (1111111111)");

        TableView<?> table = robot.lookup("#taxTable").queryTableView();
        assertEquals(2, table.getItems().size());
    }

    @Test
    void selectPayer_noIncomes_tableIsEmpty(FxRobot robot) {
        when(payerRepo.findById(2L)).thenReturn(Optional.of(payer2));
        when(incomeRepo.findAllByPayerId(2L)).thenReturn(List.of());

        robot.clickOn("Коваленко Ганна Петрівна (2222222222)");

        TableView<?> table = robot.lookup("#taxTable").queryTableView();
        assertEquals(0, table.getItems().size());
    }

    @Test
    void selectPayer_totalsUpdated(FxRobot robot) {
        when(payerRepo.findById(1L)).thenReturn(Optional.of(payer1));
        when(incomeRepo.findAllByPayerId(1L)).thenReturn(List.of(salary));

        robot.clickOn("Іваненко Олег Миколайович (1111111111)");

        Label lblTotal = robot.lookup("#lblGrandTotal").queryAs(Label.class);
        assertNotEquals("—", lblTotal.getText());
        assertTrue(lblTotal.getText().contains("грн"));
    }

    @Test
    void selectPayer_netPlusTaxEqualsGross(FxRobot robot) {
        when(payerRepo.findById(1L)).thenReturn(Optional.of(payer1));
        when(incomeRepo.findAllByPayerId(1L)).thenReturn(List.of(salary));

        robot.clickOn("Іваненко Олег Миколайович (1111111111)");

        Label lblNet   = robot.lookup("#lblNetIncome").queryAs(Label.class);
        Label lblTotal = robot.lookup("#lblGrandTotal").queryAs(Label.class);

        double net   = parseGrn(lblNet.getText());
        double total = parseGrn(lblTotal.getText());
        assertEquals(60_000.0, net + total, 1.0);
    }

    // --- Кнопка "Розрахувати" ---

    @Test
    void calculateButton_noPayer_showsAlert(FxRobot robot) {
        robot.clickOn("▶ Розрахувати");
        robot.clickOn("OK");

        TableView<?> table = robot.lookup("#taxTable").queryTableView();
        assertEquals(0, table.getItems().size());
    }

    @Test
    void calculateButton_withPayer_refreshesTable(FxRobot robot) {
        when(payerRepo.findById(1L)).thenReturn(Optional.of(payer1));
        when(incomeRepo.findAllByPayerId(1L)).thenReturn(List.of(salary));

        robot.clickOn("Іваненко Олег Миколайович (1111111111)");
        robot.clickOn("▶ Розрахувати");

        TableView<?> table = robot.lookup("#taxTable").queryTableView();
        assertEquals(1, table.getItems().size());
    }

    // --- Фільтрація ---

    @Test
    void applyFilter_byKeyword_filtersTable(FxRobot robot) {
        when(payerRepo.findById(1L)).thenReturn(Optional.of(payer1));
        when(incomeRepo.findAllByPayerId(1L)).thenReturn(List.of(salary, royalty));

        robot.clickOn("Іваненко Олег Миколайович (1111111111)");
        robot.clickOn("Пошук та фільтрація");
        robot.clickOn("#tfTypeKeyword").write("Заробітна");
        robot.clickOn("Застосувати");

        TableView<?> table = robot.lookup("#taxTable").queryTableView();
        assertEquals(1, table.getItems().size());
    }

    @Test
    void applyFilter_byTaxRange_filtersCorrectly(FxRobot robot) {
        when(payerRepo.findById(1L)).thenReturn(Optional.of(payer1));
        when(incomeRepo.findAllByPayerId(1L)).thenReturn(List.of(salary, royalty));

        robot.clickOn("Іваненко Олег Миколайович (1111111111)");
        robot.clickOn("Пошук та фільтрація");
        // salary: сукупний податок ~13800; royalty: ~2300
        robot.clickOn("#tfMinTax").write("10000");
        robot.clickOn("#tfMaxTax").write("20000");
        robot.clickOn("Застосувати");

        TableView<?> table = robot.lookup("#taxTable").queryTableView();
        assertEquals(1, table.getItems().size());
    }

    @Test
    void applyFilter_minGreaterThanMax_showsError(FxRobot robot) {
        when(payerRepo.findById(1L)).thenReturn(Optional.of(payer1));
        when(incomeRepo.findAllByPayerId(1L)).thenReturn(List.of(salary));

        robot.clickOn("Іваненко Олег Миколайович (1111111111)");
        robot.clickOn("Пошук та фільтрація");
        robot.clickOn("#tfMinTax").write("9000");
        robot.clickOn("#tfMaxTax").write("1000");
        robot.clickOn("Застосувати");
        robot.clickOn("OK");

        TableView<?> table = robot.lookup("#taxTable").queryTableView();
        assertEquals(1, table.getItems().size());
    }

    @Test
    void applyFilter_invalidNumber_showsError(FxRobot robot) {
        when(payerRepo.findById(1L)).thenReturn(Optional.of(payer1));
        when(incomeRepo.findAllByPayerId(1L)).thenReturn(List.of(salary));

        robot.clickOn("Іваненко Олег Миколайович (1111111111)");
        robot.clickOn("Пошук та фільтрація");
        robot.clickOn("#tfMinTax").write("abc");
        robot.clickOn("Застосувати");
        robot.clickOn("OK");
    }

    @Test
    void resetFilter_restoresAllRows(FxRobot robot) {
        when(payerRepo.findById(1L)).thenReturn(Optional.of(payer1));
        when(incomeRepo.findAllByPayerId(1L)).thenReturn(List.of(salary, royalty));

        robot.clickOn("Іваненко Олег Миколайович (1111111111)");
        robot.clickOn("Пошук та фільтрація");
        robot.clickOn("#tfTypeKeyword").write("Заробітна");
        robot.clickOn("Застосувати");

        TableView<?> table = robot.lookup("#taxTable").queryTableView();
        assertEquals(1, table.getItems().size());

        robot.clickOn("Скинути");
        assertEquals(2, table.getItems().size());
    }

    @Test
    void sortOrder_desc_largerTaxFirst(FxRobot robot) {
        when(payerRepo.findById(1L)).thenReturn(Optional.of(payer1));
        when(incomeRepo.findAllByPayerId(1L)).thenReturn(List.of(salary, royalty));

        robot.clickOn("Іваненко Олег Миколайович (1111111111)");
        robot.clickOn("Пошук та фільтрація");
        robot.clickOn("#cbSortOrder");
        robot.clickOn("За зменшенням");
        robot.clickOn("Застосувати");

        TableView<TaxSummary> table = robot.lookup("#taxTable").queryTableView();
        if (table.getItems().size() >= 2) {
            double first  = table.getItems().get(0).getTotalTax();
            double second = table.getItems().get(1).getTotalTax();
            assertTrue(first >= second, "Перший рядок повинен мати більший або рівний податок");
        }
    }

    // --- Видалення платника ---

    @Test
    void deletePayer_noPayer_showsAlert(FxRobot robot) {
        robot.clickOn("✕ Видалити");
        robot.clickOn("OK");

        ListView<?> listView = robot.lookup("#payerListView").queryListView();
        assertEquals(2, listView.getItems().size());
    }

    @Test
    void deletePayer_withPayer_callsServiceAndRefreshes(FxRobot robot) {
        when(payerRepo.findById(1L)).thenReturn(Optional.of(payer1));
        when(incomeRepo.findAllByPayerId(1L)).thenReturn(List.of());
        when(payerRepo.findAll())
                .thenReturn(List.of(payer1, payer2))
                .thenReturn(List.of(payer2));

        robot.clickOn("Іваненко Олег Миколайович (1111111111)");
        robot.clickOn("✕ Видалити");
        robot.clickOn("Так");

        ListView<?> listView = robot.lookup("#payerListView").queryListView();
        assertEquals(1, listView.getItems().size());
        verify(payerRepo).deleteById(1L);
    }

    // --- Видалення доходу ---

    @Test
    void deleteIncome_noRow_showsAlert(FxRobot robot) {
        robot.clickOn("✕ Дохід");
        robot.clickOn("OK");
    }

    // --- Початковий стан підсумкових міток ---

    @Test
    void initialState_totalsShowDash(FxRobot robot) {
        verifyThat("#lblTotalIncomeTax", hasText("—"));
        verifyThat("#lblTotalMilitary",  hasText("—"));
        verifyThat("#lblGrandTotal",     hasText("—"));
        verifyThat("#lblNetIncome",      hasText("—"));
    }

    // --- Допоміжний метод ---

    private double parseGrn(String text) {
        return Double.parseDouble(
                text.replace(" грн", "").replace(",", ".").replace("\u00a0", "").replace(" ", ""));
    }
}