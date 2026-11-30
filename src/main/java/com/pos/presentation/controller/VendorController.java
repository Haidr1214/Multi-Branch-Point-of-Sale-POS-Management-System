package com.pos.presentation.controller;

import com.pos.business.factory.ServiceFactory;
import com.pos.business.service.ProductService;
import com.pos.business.service.VendorService;
import com.pos.model.Product;
import com.pos.model.Vendor;
import com.pos.presentation.navigation.SceneNavigator;
import com.pos.presentation.util.Ui;
import javafx.fxml.FXML;
import javafx.scene.control.*;

/** Vendor records and the products each vendor supplies (Branch Manager and Data Entry Operator). */
public class VendorController {
    @FXML private TableView<Vendor> vendorTable;
    @FXML private TableColumn<Vendor, String> idCol, nameCol, contactCol;
    @FXML private TableColumn<Vendor, Number> countCol;
    @FXML private TextField idField, nameField, contactField;
    @FXML private Label formTitle;
    @FXML private Button addButton, updateButton, deleteButton;
    @FXML private ListView<Product> linkedList;
    @FXML private ComboBox<Product> productCombo;

    private final VendorService vendors = ServiceFactory.getInstance().getVendorService();
    private final ProductService products = ServiceFactory.getInstance().getProductService();

    @FXML
    private void initialize() {
        Ui.column(idCol, Vendor::getVendorId);
        Ui.column(nameCol, Vendor::getName);
        Ui.column(contactCol, Vendor::getContactInfo);
        countCol.setCellValueFactory(d -> new javafx.beans.property.SimpleIntegerProperty(d.getValue().getProducts().size()));
        vendorTable.getSelectionModel().selectedItemProperty().addListener((o, old, v) -> {
            if (v != null) edit(v);
        });
        Ui.async(products::listProducts, list -> productCombo.getItems().setAll(list));
        refresh(null);
    }

    private void refresh(String reselectId) {
        Ui.async(vendors::listVendors, list -> {
            vendorTable.getItems().setAll(list);
            if (reselectId != null) {
                list.stream().filter(v -> v.getVendorId().equals(reselectId)).findFirst()
                        .ifPresent(v -> vendorTable.getSelectionModel().select(v));
            }
        });
    }

    private void edit(Vendor v) {
        formTitle.setText("Edit " + v.getVendorId());
        idField.setText(v.getVendorId());
        idField.setDisable(true);
        nameField.setText(v.getName());
        contactField.setText(v.getContactInfo());
        addButton.setDisable(true);
        updateButton.setDisable(false);
        deleteButton.setDisable(false);
        linkedList.getItems().setAll(v.getProducts());
    }

    @FXML
    private void onClear() {
        vendorTable.getSelectionModel().clearSelection();
        formTitle.setText("Add vendor");
        idField.setDisable(false);
        idField.clear();
        nameField.clear();
        contactField.clear();
        addButton.setDisable(false);
        updateButton.setDisable(true);
        deleteButton.setDisable(true);
        linkedList.getItems().clear();
    }

    @FXML
    private void onAdd() {
        Vendor v = new Vendor(idField.getText(), nameField.getText(), contactField.getText());
        Ui.async(() -> {
            vendors.addVendor(v);
            return v.getVendorId();
        }, id -> {
            onClear();
            refresh(id);
        });
    }

    @FXML
    private void onUpdate() {
        Vendor sel = vendorTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        Vendor v = new Vendor(sel.getVendorId(), nameField.getText(), contactField.getText());
        v.setProducts(new java.util.ArrayList<>(sel.getProducts()));
        Ui.async(() -> {
            vendors.updateVendor(v);
            return v.getVendorId();
        }, id -> refresh(id));
    }

    @FXML
    private void onDelete() {
        Vendor sel = vendorTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        if (!SceneNavigator.getInstance().confirm("Delete vendor", "Delete " + sel.getName() + "?")) return;
        Ui.async(() -> {
            vendors.deleteVendor(sel.getVendorId());
            return null;
        }, x -> {
            onClear();
            refresh(null);
        });
    }

    @FXML
    private void onLink() {
        Vendor sel = vendorTable.getSelectionModel().getSelectedItem();
        Product p = productCombo.getValue();
        if (sel == null || p == null) {
            Ui.showError("Select a vendor and a product");
            return;
        }
        Ui.async(() -> {
            vendors.linkProduct(sel.getVendorId(), p.getProductId());
            return sel.getVendorId();
        }, id -> refresh(id));
    }

    @FXML
    private void onUnlink() {
        Vendor sel = vendorTable.getSelectionModel().getSelectedItem();
        Product p = linkedList.getSelectionModel().getSelectedItem();
        if (sel == null || p == null) {
            Ui.showError("Select a vendor and one of its products");
            return;
        }
        Ui.async(() -> {
            vendors.unlinkProduct(sel.getVendorId(), p.getProductId());
            return sel.getVendorId();
        }, id -> refresh(id));
    }
}
