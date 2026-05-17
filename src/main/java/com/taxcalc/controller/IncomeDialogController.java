package com.taxcalc.controller;

import com.taxcalc.model.*;
import com.taxcalc.service.FopValidatorService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

import java.time.LocalDate;

/**
 * Контролер діалогу додавання / редагування доходу.
 * Динамічно показує специфічні поля залежно від обраного типу доходу.
 */
public class IncomeDialogController {

    // ── Загальні поля ─────────────────────────────────────────────────────────
    @FXML private ComboBox<String>  cbIncomeType;
    @FXML private TextField         tfAmount;
    @FXML private DatePicker        dpDate;
    @FXML private TextField         tfDescription;

    // ── Специфічні поля (показуються/ховаються) ───────────────────────────────
    @FXML private GridPane          paneSpecific;
    @FXML private CheckBox          cbPrimaryEmployment;   // SalaryIncome
    @FXML private ComboBox<String>  cbDonorRelation;       // GiftIncome
    @FXML private CheckBox          cbFromRelative;        // ForeignTransferIncome
    @FXML private TextField         tfKvedCode;            // FopIncome
    @FXML private ComboBox<String>  cbPropertyType;        // PropertySaleIncome
    @FXML private Spinner<Integer>  spSaleNumber;          // PropertySaleIncome
    @FXML private Spinner<Integer>  spVehicleYear;         // VehicleTax / PropertySaleIncome
    @FXML private Spinner<Integer>  spEngineVolume;        // VehicleTax
    @FXML private Label lblVehicleYear;

    private TaxPayer payer;
    private Income   existingIncome;
    private Income   resultIncome;
    private boolean  saved = false;

    private final FopValidatorService fopValidator = new FopValidatorService();

    private static final String[] INCOME_TYPES = {
        "Зарплата", "Авторська винагорода", "Продаж майна",
        "Подарунок", "Переказ з-за кордону", "Дохід ФОП",
        "Матеріальна допомога", "Транспортний податок"
    };

    @FXML
    public void initialize() {
        cbIncomeType.setItems(FXCollections.observableArrayList(INCOME_TYPES));
        cbIncomeType.getSelectionModel().selectFirst();

        cbDonorRelation.setItems(FXCollections.observableArrayList(
                "Родич 1-го ступеня", "Інша фізична особа", "Юридична особа / нерезидент"));
        cbDonorRelation.getSelectionModel().select(1);

        cbPropertyType.setItems(FXCollections.observableArrayList(
                "Нерухомість", "Транспортний засіб", "Інше"));
        cbPropertyType.getSelectionModel().selectFirst();

        spSaleNumber.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 10, 1));
        spVehicleYear.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(1990, LocalDate.now().getYear(), 2021));
        spEngineVolume.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(500, 10000, 3001));

        dpDate.setValue(LocalDate.now());

        dpDate.setDayCellFactory(dp -> new DateCell() {
            @Override public void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setDisable(empty || date.isAfter(LocalDate.now()));
            }
        });

        cbIncomeType.setOnAction(e -> updateSpecificFields());
        updateSpecificFields();
    }

    public void setContext(TaxPayer payer, Income existing) {
        this.payer = payer;
        this.existingIncome = existing;
        if (existing != null) populateFromExisting(existing);
    }

    @FXML
    private void onSave() {
        if (!validate()) return;
        resultIncome = buildIncome();
        if (existingIncome != null) resultIncome.setId(existingIncome.getId());
        saved = true;
        closeStage();
    }

    @FXML
    private void onCancel() {
        closeStage();
    }

    public boolean isSaved()    { return saved; }
    public Income  getIncome()  { return resultIncome; }

    // ── Приватні методи ────────────────────────────────────────────────────────

    private void updateSpecificFields() {
        String type = cbIncomeType.getValue();
        if (type == null) return;

        // Скидаємо видимість усіх специфічних полів
        cbPrimaryEmployment.setVisible(false);
        cbDonorRelation.setVisible(false);
        cbFromRelative.setVisible(false);
        tfKvedCode.setVisible(false);
        cbPropertyType.setVisible(false);
        spSaleNumber.setVisible(false);
        spVehicleYear.setVisible(false);
        spEngineVolume.setVisible(false);

        switch (type) {
            case "Зарплата"              -> cbPrimaryEmployment.setVisible(true);
            case "Подарунок"             -> cbDonorRelation.setVisible(true);
            case "Переказ з-за кордону"  -> cbFromRelative.setVisible(true);
            case "Дохід ФОП"             -> tfKvedCode.setVisible(true);
            case "Продаж майна"          -> {
                cbPropertyType.setVisible(true);
                spSaleNumber.setVisible(true);
                spVehicleYear.setVisible(true);
                cbPropertyType.setOnAction(ev -> updateVehicleYearLabel());
                updateVehicleYearLabel();
            }
            case "Транспортний податок"  -> {
                spVehicleYear.setVisible(true);
                spEngineVolume.setVisible(true);
            }
        }
    }

    private Income buildIncome() {
        double amount      = Double.parseDouble(tfAmount.getText().trim());
        LocalDate date     = dpDate.getValue();
        String description = tfDescription.getText();

        return switch (cbIncomeType.getValue()) {
            case "Зарплата" ->
                    new SalaryIncome(amount, date, description, cbPrimaryEmployment.isSelected());
            case "Авторська винагорода" ->
                    new RoyaltyIncome(amount, date, description);
            case "Продаж майна" -> {
                PropertySaleIncome.PropertyType pt = switch (cbPropertyType.getValue()) {
                    case "Транспортний засіб" -> PropertySaleIncome.PropertyType.VEHICLE;
                    case "Інше"               -> PropertySaleIncome.PropertyType.OTHER;
                    default                   -> PropertySaleIncome.PropertyType.REAL_ESTATE;
                };
                PropertySaleIncome psi = new PropertySaleIncome(amount, date, description,
                        pt, spSaleNumber.getValue());
                psi.setVehicleYear(spVehicleYear.getValue());
                yield psi;
            }
            case "Подарунок" -> {
                GiftIncome.DonorRelation rel = switch (cbDonorRelation.getValue()) {
                    case "Родич 1-го ступеня"              -> GiftIncome.DonorRelation.FIRST_DEGREE_RELATIVE;
                    case "Юридична особа / нерезидент"     -> GiftIncome.DonorRelation.LEGAL_ENTITY_OR_NON_RESIDENT;
                    default                                -> GiftIncome.DonorRelation.OTHER_INDIVIDUAL;
                };
                yield new GiftIncome(amount, date, description, rel);
            }
            case "Переказ з-за кордону" ->
                    new ForeignTransferIncome(amount, date, description, cbFromRelative.isSelected());
            case "Дохід ФОП" ->
                    new FopIncome(amount, date, description, tfKvedCode.getText().trim());
            case "Матеріальна допомога" ->
                    new FinancialAidIncome(amount, date, description);
            case "Транспортний податок" ->
                    new VehicleTax(spVehicleYear.getValue(), spEngineVolume.getValue(), date, description);
            default ->
                    new FinancialAidIncome(amount, date, description);
        };
    }

    private void populateFromExisting(Income inc) {
        tfAmount.setText(String.valueOf(inc.getAmount()));
        dpDate.setValue(inc.getDate());
        tfDescription.setText(inc.getDescription());
        // Тип вибирається автоматично по класу
        if (inc instanceof SalaryIncome s) {
            cbIncomeType.setValue("Зарплата");
            cbPrimaryEmployment.setSelected(s.isPrimaryEmployment());
        } else if (inc instanceof RoyaltyIncome) {
            cbIncomeType.setValue("Авторська винагорода");
        } else if (inc instanceof GiftIncome g) {
            cbIncomeType.setValue("Подарунок");
        } else if (inc instanceof FopIncome f) {
            cbIncomeType.setValue("Дохід ФОП");
            tfKvedCode.setText(f.getKvedCode());
        } else if (inc instanceof FinancialAidIncome) {
            cbIncomeType.setValue("Матеріальна допомога");
        } else if (inc instanceof ForeignTransferIncome ft) {
            cbIncomeType.setValue("Переказ з-за кордону");
            cbFromRelative.setSelected(ft.isFromFirstDegreeRelative());
        } else if (inc instanceof VehicleTax vt) {
            cbIncomeType.setValue("Транспортний податок");
            spVehicleYear.getValueFactory().setValue(vt.getVehicleYear());
            spEngineVolume.getValueFactory().setValue(vt.getEngineVolume());
        }
        updateSpecificFields();
    }

    private void updateVehicleYearLabel() {
        String prop = cbPropertyType.getValue();
        if ("Транспортний засіб".equals(prop)) {
            lblVehicleYear.setText("Рік випуску авто:");
        } else {
            lblVehicleYear.setText("Рік придбання:");
        }
    }

    private boolean validate() {
        try {
            double val = Double.parseDouble(tfAmount.getText().trim());
            if (val < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            new Alert(Alert.AlertType.WARNING, "Введіть коректну суму доходу (≥ 0).", ButtonType.OK).showAndWait();
            return false;
        }
        if (dpDate.getValue() == null) {
            new Alert(Alert.AlertType.WARNING, "Оберіть дату доходу.", ButtonType.OK).showAndWait();
            return false;
        }
        if (dpDate.getValue().isAfter(LocalDate.now())) {
            new Alert(Alert.AlertType.WARNING,
                    "Дата доходу не може бути в майбутньому.",
                    ButtonType.OK).showAndWait();
            return false;
        }
        if ("Дохід ФОП".equals(cbIncomeType.getValue())) {
            String kved = tfKvedCode.getText().trim();
            if (kved.isBlank()) {
                new Alert(Alert.AlertType.WARNING, "Введіть код КВЕД.", ButtonType.OK).showAndWait();
                return false;
            }
            if (!kved.matches("\\d{2}(\\.\\d{2})?")) {
                new Alert(Alert.AlertType.WARNING,
                        "Невірний формат КВЕД: '" + kved + "'.\n" +
                                "Очікується формат: 62 або 62.01",
                        ButtonType.OK).showAndWait();
                return false;
            }
            if (!fopValidator.isKvedAllowedForSimplifiedSystem(kved)) {
                new Alert(Alert.AlertType.WARNING,
                        "КВЕД " + kved + " заборонений для спрощеної системи (ст. 291.5 ПКУ).\n" +
                        "Дохід буде розраховано за загальною ставкою 18 %.", ButtonType.OK).showAndWait();
            }
        }
        return true;
    }

    private void closeStage() {
        ((Stage) cbIncomeType.getScene().getWindow()).close();
    }
}
