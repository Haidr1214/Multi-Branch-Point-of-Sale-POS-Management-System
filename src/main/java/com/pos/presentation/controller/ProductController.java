package com.pos.presentation.controller;

import com.pos.business.event.DataChangeEvent;
import com.pos.business.event.DataChangeListener;
import com.pos.business.event.StockUpdatedEvent;
import com.pos.business.event.SyncStatusChangedEvent;
import com.pos.business.exception.DatabaseUnavailableException;
import com.pos.business.factory.ServiceFactory;
import com.pos.business.service.InventoryService;
import com.pos.business.service.ProductService;
import com.pos.business.service.SyncService;
import com.pos.model.*;
import com.pos.presentation.util.Disposable;
import com.pos.presentation.util.Ui;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;

/**
 * Products, categories, branch stock and stock activity for the Data Entry Operator. It is an
 * observer: it refreshes when stock changes or when the offline queue changes. If the database is
 * unreachable while adding a product, the product is queued locally and uploaded later.
 */
public class ProductController implements DataChangeListener, Disposable {
    @FXML private HBox offlineBanner;
    @FXML private Label offlineLabel, formTitle, stockSelected;
    @FXML private Button syncButton, addButton, updateButton, deleteButton;
    @FXML private TextField searchField, idField, nameField, newCategoryField, costField, priceField, unitField,
            cartonField, qtyField, deltaField;
    @FXML private ComboBox<Category> filterCombo, categoryCombo;
    @FXML private ComboBox<MovementType> typeCombo;
    @FXML private TableView<Product> productTable;
    @FXML private TableColumn<Product, String> idCol, nameCol, catCol, costCol, priceCol, marginCol;
    @FXML private TableView<BranchInventory> stockTable;
    @FXML private TableColumn<BranchInventory, String> stIdCol, stNameCol, stCatCol, stStatusCol;
    @FXML private TableColumn<BranchInventory, Number> stQtyCol, stThrCol;
    @FXML private TableView<StockMovement> moveTable;
    @FXML private TableColumn<StockMovement, String> mvTimeCol, mvProductCol, mvTypeCol, mvByCol;
    @FXML private TableColumn<StockMovement, Number> mvQtyCol;

    private final ServiceFactory f = ServiceFactory.getInstance();
    private final ProductService products = f.getProductService();
    private final InventoryService inventory = f.getInventoryService();
    private final SyncService sync = f.getSyncService();
    private final String branch = f.getAuthService().getCurrentUser().getBranchCode();
    private static final Category ALL = new Category(0, "All categories");

    @FXML
    private void initialize() {
        Ui.column(idCol, Product::getProductId);
        Ui.column(nameCol, Product::getName);
        Ui.column(catCol, p -> p.getCategory().getName());
        Ui.column(costCol, p -> String.format("%.2f", p.getOriginalPrice()));
        Ui.column(priceCol, p -> String.format("%.2f", p.getSalePrice()));
        Ui.column(marginCol, p -> String.format("%.0f%%", p.getProfitMargin()));
        Ui.column(stIdCol, i -> i.getProduct().getProductId());
        Ui.column(stNameCol, i -> i.getProduct().getName());
        Ui.column(stCatCol, i -> i.getProduct().getCategory().getName());
        Ui.column(stStatusCol, i -> !i.isInStock() ? "Out of stock" : i.isLowStock() ? "Low stock" : "OK");
        stQtyCol.setCellValueFactory(d -> new javafx.beans.property.SimpleIntegerProperty(d.getValue().getQuantity()));
        stThrCol.setCellValueFactory(d -> new javafx.beans.property.SimpleIntegerProperty(d.getValue().getLowStockThreshold()));
        stockTable.setRowFactory(t -> new TableRow<>() {
            @Override
            protected void updateItem(BranchInventory i, boolean empty) {
                super.updateItem(i, empty);
                setStyle(empty || i == null ? "" : !i.isInStock() ? "-fx-background-color: #fee2e2;"
                        : i.isLowStock() ? "-fx-background-color: #fef3c7;" : "");
            }
        });
        DateTimeFormatter tf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        Ui.column(mvTimeCol, m -> m.getTimestamp().format(tf));
        Ui.column(mvProductCol, m -> m.getProduct().getName());
        Ui.column(mvTypeCol, m -> m.getType().name());
        Ui.column(mvByCol, StockMovement::getPerformedBy);
        mvQtyCol.setCellValueFactory(d -> new javafx.beans.property.SimpleIntegerProperty(d.getValue().getQuantityChange()));
        typeCombo.getItems().setAll(MovementType.RESTOCK, MovementType.ADJUSTMENT);
        typeCombo.getSelectionModel().selectFirst();
        qtyField.setText("0");
        productTable.getSelectionModel().selectedItemProperty().addListener((o, old, p) -> {
            if (p != null) edit(p);
        });
        stockTable.getSelectionModel().selectedItemProperty().addListener((o, old, i) -> {
            if (i != null) stockSelected.setText(i.getProduct().getName() + " - currently " + i.getQuantity() + " in stock");
        });
        searchField.textProperty().addListener((o, a, b) -> loadProducts());
        filterCombo.valueProperty().addListener((o, a, b) -> loadProducts());
        f.getEventPublisher().subscribe(this);
        loadCategories();
        loadProducts();
        loadStock();
        updateBanner(sync.pendingCount());
    }

    @Override
    public void dispose() {
        f.getEventPublisher().unsubscribe(this);
    }

    /** Observer callback: may arrive on any thread. */
    @Override
    public void onChange(DataChangeEvent e) {
        Platform.runLater(() -> {
            if (e instanceof SyncStatusChangedEvent s) {
                updateBanner(s.getPendingCount());
            } else if (e instanceof StockUpdatedEvent) {
                loadStock();
            }
        });
    }

    private void updateBanner(int pending) {
        boolean show = pending > 0;
        offlineBanner.setVisible(show);
        offlineBanner.setManaged(show);
        offlineLabel.setText(pending + " product(s) saved offline are waiting to be uploaded.");
    }

    private void loadCategories() {
        Ui.async(products::listCategories, list -> {
            Category selFilter = filterCombo.getValue();
            Category selForm = categoryCombo.getValue();
            filterCombo.getItems().setAll(ALL);
            filterCombo.getItems().addAll(list);
            filterCombo.setValue(selFilter == null ? ALL : selFilter);
            categoryCombo.getItems().setAll(list);
            if (selForm != null) categoryCombo.setValue(selForm);
        }, e -> { /* offline: keep what we have */ });
    }

    private void loadProducts() {
        String term = searchField.getText();
        Category cat = filterCombo.getValue();
        Ui.async(() -> {
            List<Product> list = products.search(term);
            if (cat != null && cat.getCategoryId() != 0) {
                list = list.stream().filter(p -> p.getCategory().getCategoryId() == cat.getCategoryId()).toList();
            }
            return list;
        }, list -> productTable.getItems().setAll(list), e -> { /* offline */ });
    }

    private void loadStock() {
        Ui.async(() -> new Object[] {inventory.getInventory(branch), inventory.getMovements(branch)}, r -> {
            @SuppressWarnings("unchecked") List<BranchInventory> inv = (List<BranchInventory>) r[0];
            @SuppressWarnings("unchecked") List<StockMovement> mv = (List<StockMovement>) r[1];
            stockTable.getItems().setAll(inv);
            moveTable.getItems().setAll(mv);
        }, e -> { /* offline */ });
    }

    private void edit(Product p) {
        formTitle.setText("Edit " + p.getProductId());
        idField.setText(p.getProductId());
        idField.setDisable(true);
        nameField.setText(p.getName());
        categoryCombo.getItems().stream().filter(c -> c.getCategoryId() == p.getCategory().getCategoryId())
                .findFirst().ifPresent(categoryCombo::setValue);
        costField.setText(String.valueOf(p.getOriginalPrice()));
        priceField.setText(String.valueOf(p.getSalePrice()));
        unitField.setText(String.valueOf(p.getPriceByUnit()));
        cartonField.setText(String.valueOf(p.getPriceByCarton()));
        qtyField.setDisable(true);
        addButton.setDisable(true);
        updateButton.setDisable(false);
        deleteButton.setDisable(false);
    }

    @FXML
    private void onClear() {
        productTable.getSelectionModel().clearSelection();
        formTitle.setText("Add product");
        idField.setDisable(false);
        qtyField.setDisable(false);
        for (TextField t : new TextField[] {idField, nameField, newCategoryField, costField, priceField, unitField, cartonField}) t.clear();
        qtyField.setText("0");
        categoryCombo.setValue(null);
        addButton.setDisable(false);
        updateButton.setDisable(true);
        deleteButton.setDisable(true);
    }

    private Product readForm() {
        Product p = new Product();
        p.setProductId(idField.getText());
        p.setName(nameField.getText());
        p.setCategory(categoryCombo.getValue());
        p.setOriginalPrice(Ui.parseDouble(costField.getText(), "Original price"));
        p.setSalePrice(Ui.parseDouble(priceField.getText(), "Sale price"));
        p.setPriceByUnit(unitField.getText().isBlank() ? p.getSalePrice() : Ui.parseDouble(unitField.getText(), "Price by unit"));
        p.setPriceByCarton(cartonField.getText().isBlank() ? 0 : Ui.parseDouble(cartonField.getText(), "Price by carton"));
        return p;
    }

    @FXML
    private void onAdd() {
        final Product p;
        final int qty;
        try {
            p = readForm();
            qty = Ui.parseInt(qtyField.getText().isBlank() ? "0" : qtyField.getText(), "Opening stock");
        } catch (RuntimeException e) {
            Ui.showError(e);
            return;
        }
        Ui.async(() -> {
            products.addProduct(p, qty);
            return Boolean.TRUE;
        }, ok -> {
            onClear();
            loadProducts();
            loadStock();
        }, err -> {
            if (err instanceof DatabaseUnavailableException) {
                try {
                    sync.saveOffline(new PendingProduct(p, branch, qty));
                    onClear();
                    Ui.showInfo("The database is not reachable. '" + p.getName()
                            + "' was saved offline and will be uploaded when the connection is back.");
                } catch (RuntimeException ex) {
                    Ui.showError(ex);
                }
            } else {
                Ui.showError(err);
            }
        });
    }

    @FXML
    private void onUpdate() {
        final Product p;
        try {
            p = readForm();
        } catch (RuntimeException e) {
            Ui.showError(e);
            return;
        }
        Ui.async(() -> {
            products.updateProduct(p);
            return null;
        }, x -> {
            onClear();
            loadProducts();
            loadStock();
        });
    }

    @FXML
    private void onDelete() {
        Product sel = productTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        if (!com.pos.presentation.navigation.SceneNavigator.getInstance().confirm("Delete product",
                "Delete " + sel.getName() + " from the catalogue?")) return;
        Ui.async(() -> {
            products.deleteProduct(sel.getProductId());
            return null;
        }, x -> {
            onClear();
            loadProducts();
            loadStock();
        });
    }

    @FXML
    private void onAddCategory() {
        String name = newCategoryField.getText();
        Ui.async(() -> products.addCategory(name), c -> {
            newCategoryField.clear();
            loadCategories();
            categoryCombo.setValue(c);
        });
    }

    @FXML
    private void onApplyStock() {
        BranchInventory sel = stockTable.getSelectionModel().getSelectedItem();
        MovementType type = typeCombo.getValue();
        if (sel == null) {
            Ui.showError("Select a product in the stock table first");
            return;
        }
        Ui.async(() -> {
            int delta = Ui.parseInt(deltaField.getText(), "Quantity");
            inventory.adjustStock(branch, sel.getProduct().getProductId(), delta, type);
            return null;
        }, x -> {
            deltaField.clear();
            stockSelected.setText("Select a product in the table");
            loadStock();
        });
    }

    @FXML
    private void onSync() {
        syncButton.setDisable(true);
        Ui.async(sync::syncPending, n -> {
            syncButton.setDisable(false);
            Ui.showInfo(n + " product(s) uploaded.");
            loadProducts();
            loadStock();
        }, e -> {
            syncButton.setDisable(false);
            Ui.showError(e);
        });
    }
}
