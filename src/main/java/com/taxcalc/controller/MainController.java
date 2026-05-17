package com.taxcalc.controller;

import com.taxcalc.model.*;
import com.taxcalc.service.TaxPayerService;
import com.taxcalc.util.AppLogger;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.List;

/**
 * Головний контролер JavaFX.
 * Відповідає за відображення списку платників, їхніх доходів і розрахованих податків.
 */
public class MainController {

    // ── FXML: список платників ────────────────────────────────────────────────
    @FXML private ListView<TaxPayer>       payerListView;

    // ── FXML: таблиця зведення податків ──────────────────────────────────────
    @FXML private TableView<TaxSummary>    taxTable;
    @FXML private TableColumn<TaxSummary, String>  colType;
    @FXML private TableColumn<TaxSummary, Double>  colAmount;
    @FXML private TableColumn<TaxSummary, Double>  colIncomeTax;
    @FXML private TableColumn<TaxSummary, Double>  colMilitaryTax;
    @FXML private TableColumn<TaxSummary, Double>  colTotal;

    // ── FXML: підсумки ────────────────────────────────────────────────────────
    @FXML private Label lblTotalIncomeTax;
    @FXML private Label lblTotalMilitary;
    @FXML private Label lblGrandTotal;
    @FXML private Label lblNetIncome;

    // ── FXML: фільтр/пошук ───────────────────────────────────────────────────
    @FXML private TextField  tfMinTax;
    @FXML private TextField  tfMaxTax;
    @FXML private TextField  tfTypeKeyword;
    @FXML private ComboBox<String> cbSortOrder;

    // ── Стан ─────────────────────────────────────────────────────────────────
    private final TaxPayerService service = new TaxPayerService();
    private static final AppLogger log = AppLogger.getInstance();

    private ObservableList<TaxPayer> payerItems;
    private List<TaxSummary> currentSummaries;

    // ── Ініціалізація ─────────────────────────────────────────────────────────

    @FXML
    public void initialize() {
        setupTable();
        setupSortCombo();
        loadPayers();

        payerListView.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, selected) -> {
                    if (selected != null) onPayerSelected(selected);
                });
    }

    // ── Платники ──────────────────────────────────────────────────────────────

    @FXML
    private void onAddPayer() {
        openPayerDialog(null);
    }

    @FXML
    private void onEditPayer() {
        TaxPayer selected = payerListView.getSelectionModel().getSelectedItem();
        if (selected == null) { showInfo("Оберіть платника для редагування."); return; }
        openPayerDialog(selected);
    }

    @FXML
    private void onDeletePayer() {
        TaxPayer selected = payerListView.getSelectionModel().getSelectedItem();
        if (selected == null) { showInfo("Оберіть платника для видалення."); return; }
        if (confirmAction("Видалити платника '" + selected.getFullName() + "' та всі його доходи?")) {
            service.deletePayer(selected.getId());
            loadPayers();
            taxTable.getItems().clear();
            clearTotals();
        }
    }

    // ── Доходи ────────────────────────────────────────────────────────────────

    @FXML
    private void onAddIncome() {
        TaxPayer selected = payerListView.getSelectionModel().getSelectedItem();
        if (selected == null) { showInfo("Спочатку оберіть платника."); return; }
        openIncomeDialog(selected, null);
    }

    @FXML
    private void onDeleteIncome() {
        TaxSummary selectedRow = taxTable.getSelectionModel().getSelectedItem();
        if (selectedRow == null) { showInfo("Оберіть запис доходу для видалення."); return; }
        if (confirmAction("Видалити обраний запис доходу?")) {
            service.deleteIncome(selectedRow.getIncome().getId());
            refreshTaxTable();
        }
    }

    // ── Розрахунок та фільтрація ──────────────────────────────────────────────

    @FXML
    private void onCalculate() {
        TaxPayer selected = payerListView.getSelectionModel().getSelectedItem();
        if (selected == null) { showInfo("Оберіть платника для розрахунку."); return; }
        refreshTaxTable();
    }

    @FXML
    private void onApplyFilter() {
        if (currentSummaries == null) return;
        List<TaxSummary> filtered = currentSummaries;

        // Фільтр за типом
        String keyword = tfTypeKeyword.getText();
        if (keyword != null && !keyword.isBlank()) {
            filtered = service.filterByIncomeType(filtered, keyword);
        }

        // Фільтр за діапазоном суми податку
        try {
            String minStr = tfMinTax.getText();
            String maxStr = tfMaxTax.getText();
            boolean hasMin = minStr != null && !minStr.isBlank();
            boolean hasMax = maxStr != null && !maxStr.isBlank();
            if (hasMin || hasMax) {
                double min = hasMin ? Double.parseDouble(minStr) : 0;
                double max = hasMax ? Double.parseDouble(maxStr) : Double.MAX_VALUE;
                if (min > max) {
                    showError("Мінімальна сума не може перевищувати максимальну.\n" +
                            "Мін: " + min + ", Макс: " + max);
                    return;
                }
                filtered = service.filterByTaxRange(filtered, min, max);
            }
        } catch (NumberFormatException e) {
            showError("Введіть коректні числові значення для діапазону.");
            return;
        }

        // Сортування
        String sortOrder = cbSortOrder.getValue();
        if ("За зменшенням".equals(sortOrder)) {
            filtered = service.sortByTaxDesc(filtered);
        } else {
            filtered = service.sortByTaxAsc(filtered);
        }

        taxTable.setItems(FXCollections.observableArrayList(filtered));
        updateTotals(filtered);
    }

    @FXML
    private void onResetFilter() {
        tfMinTax.clear();
        tfMaxTax.clear();
        tfTypeKeyword.clear();
        if (currentSummaries != null) {
            taxTable.setItems(FXCollections.observableArrayList(currentSummaries));
            updateTotals(currentSummaries);
        }
    }

    // ── Приватні методи ────────────────────────────────────────────────────────

    private void loadPayers() {
        payerItems = FXCollections.observableArrayList(service.getAllPayers());
        payerListView.setItems(payerItems);
        payerListView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(TaxPayer item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getFullName() + " (" + item.getTaxId() + ")");
            }
        });
    }

    private void onPayerSelected(TaxPayer payer) {
        log.info("Обрано платника: {}", payer.getFullName());
        refreshTaxTable();
    }

    private void refreshTaxTable() {
        TaxPayer selected = payerListView.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        currentSummaries = service.calculateTaxesForPayer(selected.getId());
        taxTable.setItems(FXCollections.observableArrayList(currentSummaries));
        updateTotals(currentSummaries);
    }

    private void updateTotals(List<TaxSummary> summaries) {
        double incomeTax  = summaries.stream().mapToDouble(TaxSummary::getIncomeTax).sum();
        double military   = summaries.stream().mapToDouble(TaxSummary::getMilitaryTax).sum();
        double grand      = summaries.stream().mapToDouble(TaxSummary::getTotalTax).sum();
        double gross      = summaries.stream().mapToDouble(TaxSummary::getIncomeAmount).sum();

        lblTotalIncomeTax.setText(String.format("%.2f грн", incomeTax));
        lblTotalMilitary.setText(String.format("%.2f грн", military));
        lblGrandTotal.setText(String.format("%.2f грн", grand));
        lblNetIncome.setText(String.format("%.2f грн", gross - grand));
    }

    private void clearTotals() {
        lblTotalIncomeTax.setText("—");
        lblTotalMilitary.setText("—");
        lblGrandTotal.setText("—");
        lblNetIncome.setText("—");
    }

    private void setupTable() {
        colType.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().getIncomeTypeName()));
        colAmount.setCellValueFactory(
                c -> new SimpleDoubleProperty(c.getValue().getIncomeAmount()).asObject());
        colIncomeTax.setCellValueFactory(
                c -> new SimpleDoubleProperty(c.getValue().getIncomeTax()).asObject());
        colMilitaryTax.setCellValueFactory(
                c -> new SimpleDoubleProperty(c.getValue().getMilitaryTax()).asObject());
        colTotal.setCellValueFactory(
                c -> new SimpleDoubleProperty(c.getValue().getTotalTax()).asObject());

        // Форматування чисел
        formatDoubleColumn(colAmount);
        formatDoubleColumn(colIncomeTax);
        formatDoubleColumn(colMilitaryTax);
        formatDoubleColumn(colTotal);
    }

    private void formatDoubleColumn(TableColumn<TaxSummary, Double> col) {
        col.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : String.format("%.2f", value));
            }
        });
    }

    private void setupSortCombo() {
        cbSortOrder.setItems(FXCollections.observableArrayList("За зменшенням", "За збільшенням"));
        cbSortOrder.setValue("За зменшенням");
    }

    private void openPayerDialog(TaxPayer existing) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/PayerDialog.fxml"));
            Parent root = loader.load();
            PayerDialogController ctrl = loader.getController();
            ctrl.setPayer(existing);

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle(existing == null ? "Новий платник" : "Редагувати платника");
            stage.setScene(new Scene(root));
            stage.showAndWait();

            if (ctrl.isSaved()) {
                TaxPayer payer = ctrl.getPayer();
                if (existing == null) {
                    service.createPayer(payer);
                } else {
                    service.updatePayer(payer);
                }
                loadPayers();
                // Виділяємо щойно збереженого платника у списку
                payerListView.getItems().stream()
                        .filter(p -> p.getTaxId().equals(payer.getTaxId()))
                        .findFirst()
                        .ifPresent(p -> {
                            payerListView.getSelectionModel().select(p);
                            payerListView.scrollTo(p);
                        });
            }
        } catch (IOException e) {
            log.error("Помилка відкриття діалогу платника: " + e.getMessage(), e);
        }
    }

    private void openIncomeDialog(TaxPayer payer, Income existing) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/IncomeDialog.fxml"));
            Parent root = loader.load();
            IncomeDialogController ctrl = loader.getController();
            ctrl.setContext(payer, existing);

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle(existing == null ? "Додати дохід" : "Редагувати дохід");
            stage.setScene(new Scene(root));
            stage.showAndWait();

            if (ctrl.isSaved()) {
                Income income = ctrl.getIncome();
                if (existing == null) {
                    service.addIncome(payer.getId(), income);
                } else {
                    service.updateIncome(income);
                }
                refreshTaxTable();
            }
        } catch (IOException e) {
            log.error("Помилка відкриття діалогу доходу: " + e.getMessage(), e);
        }
    }

    private void showInfo(String msg) {
        new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK).showAndWait();
    }

    private void showError(String msg) {
        new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK).showAndWait();
    }

    private boolean confirmAction(String msg) {
        return new Alert(Alert.AlertType.CONFIRMATION, msg, ButtonType.YES, ButtonType.NO)
                .showAndWait()
                .filter(b -> b == ButtonType.YES)
                .isPresent();
    }
}
