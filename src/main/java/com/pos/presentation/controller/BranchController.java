package com.pos.presentation.controller;

import com.pos.business.factory.ServiceFactory;
import com.pos.business.service.BranchService;
import com.pos.model.Branch;
import com.pos.presentation.util.Ui;
import javafx.fxml.FXML;
import javafx.scene.control.*;

/** Branch administration screen (Super Admin). */
public class BranchController {
    @FXML private TableView<Branch> branchTable;
    @FXML private TableColumn<Branch, String> codeCol, nameCol, cityCol, phoneCol, statusCol;
    @FXML private TableColumn<Branch, Number> employeesCol;
    @FXML private TextField codeField, nameField, cityField, addressField, phoneField;
    @FXML private Label formTitle;
    @FXML private Button saveButton, toggleButton;

    private final BranchService service = ServiceFactory.getInstance().getBranchService();
    private Branch editing;

    @FXML
    private void initialize() {
        Ui.column(codeCol, Branch::getBranchCode);
        Ui.column(nameCol, Branch::getName);
        Ui.column(cityCol, Branch::getCity);
        Ui.column(phoneCol, Branch::getPhone);
        Ui.column(statusCol, b -> b.isActive() ? "Active" : "Inactive");
        employeesCol.setCellValueFactory(d -> new javafx.beans.property.SimpleIntegerProperty(d.getValue().getEmployeeCount()));
        branchTable.getSelectionModel().selectedItemProperty().addListener((o, old, b) -> {
            if (b != null) edit(b);
        });
        refresh();
    }

    private void refresh() {
        Ui.async(service::listBranches, list -> branchTable.getItems().setAll(list));
    }

    private void edit(Branch b) {
        editing = b;
        formTitle.setText("Edit " + b.getBranchCode());
        codeField.setText(b.getBranchCode());
        codeField.setDisable(true);
        nameField.setText(b.getName());
        cityField.setText(b.getCity());
        addressField.setText(b.getAddress());
        phoneField.setText(b.getPhone());
        saveButton.setText("Save changes");
        toggleButton.setDisable(false);
        toggleButton.setText(b.isActive() ? "Deactivate branch" : "Activate branch");
    }

    @FXML
    private void onNew() {
        editing = null;
        branchTable.getSelectionModel().clearSelection();
        formTitle.setText("New branch");
        codeField.setDisable(false);
        for (TextField f : new TextField[] {codeField, nameField, cityField, addressField, phoneField}) f.clear();
        saveButton.setText("Create branch");
        toggleButton.setDisable(true);
        toggleButton.setText("Deactivate");
    }

    @FXML
    private void onSave() {
        Branch b = new Branch(codeField.getText(), nameField.getText(), cityField.getText(),
                addressField.getText(), phoneField.getText());
        boolean creating = editing == null;
        if (!creating) b.setActive(editing.isActive());
        Ui.async(() -> {
            if (creating) service.createBranch(b); else service.updateBranch(b);
            return b.getBranchCode();
        }, code -> {
            onNew();
            refresh();
        });
    }

    @FXML
    private void onToggleActive() {
        if (editing == null) return;
        Branch b = editing;
        Ui.async(() -> {
            if (b.isActive()) service.deactivateBranch(b.getBranchCode()); else service.activateBranch(b.getBranchCode());
            return null;
        }, x -> {
            onNew();
            refresh();
        });
    }
}
