package com.taxcalc.controller;

import com.taxcalc.model.FopGroup;
import com.taxcalc.model.TaxPayer;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

/**
 * Контролер діалогу створення / редагування платника податків.
 */
public class PayerDialogController {

    @FXML private TextField     tfFullName;
    @FXML private TextField     tfTaxId;
    @FXML private Spinner<Integer> spChildrenCount;
    @FXML private CheckBox      cbExempt;
    @FXML private ComboBox<FopGroup> cbFopGroup;

    private TaxPayer payer;
    private boolean saved = false;

    @FXML
    public void initialize() {
        cbFopGroup.setItems(FXCollections.observableArrayList(FopGroup.values()));
        cbFopGroup.setValue(FopGroup.NONE);

        SpinnerValueFactory<Integer> factory =
                new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 20, 0);
        spChildrenCount.setValueFactory(factory);
    }

    /** Заповнює форму даними існуючого платника (редагування). */
    public void setPayer(TaxPayer existing) {
        if (existing == null) return;
        this.payer = existing;
        tfFullName.setText(existing.getFullName());
        tfTaxId.setText(existing.getTaxId());
        spChildrenCount.getValueFactory().setValue(existing.getChildrenCount());
        cbExempt.setSelected(existing.isExempt());
        cbFopGroup.setValue(existing.getFopGroup());
    }

    @FXML
    private void onSave() {
        if (!validate()) return;

        if (payer == null) payer = new TaxPayer();
        payer.setFullName(tfFullName.getText().trim());
        payer.setTaxId(tfTaxId.getText().trim());
        payer.setChildrenCount(spChildrenCount.getValue());
        payer.setExempt(cbExempt.isSelected());
        payer.setFopGroup(cbFopGroup.getValue());

        saved = true;
        closeStage();
    }

    @FXML
    private void onCancel() {
        closeStage();
    }

    public boolean isSaved()    { return saved; }
    public TaxPayer getPayer()  { return payer; }

    // ── Приватні ─────────────────────────────────────────────────────────────

    private boolean validate() {
        StringBuilder errors = new StringBuilder();
        if (tfFullName.getText() == null || tfFullName.getText().isBlank())
            errors.append("• ПІБ є обов'язковим.\n");
        else {
            String[] parts = tfFullName.getText().trim().split("\\s+");
            if (parts.length < 3) {
                errors.append("• ПІБ повинен містити Прізвище, Ім'я та По батькові.\n");
            } else {
                for (String part : parts) {
                    if (!part.matches("[А-ЯҐЄІЇа-яґєії'\\-]+")) {
                        errors.append("• ПІБ повинен містити лише кириличні літери.\n");
                        break;
                    }
                }
            }
        }
        String taxId = tfTaxId.getText();
        if (taxId == null || taxId.isBlank())
            errors.append("• ІПН є обов'язковим.\n");
        else if (!taxId.matches("\\d{10}"))
            errors.append("• ІПН повинен містити рівно 10 цифр.\n");

        if (!errors.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, errors.toString(), ButtonType.OK).showAndWait();
            return false;
        }
        return true;
    }

    private void closeStage() {
        ((Stage) tfFullName.getScene().getWindow()).close();
    }
}
