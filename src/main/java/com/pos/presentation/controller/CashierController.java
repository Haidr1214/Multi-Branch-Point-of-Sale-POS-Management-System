package com.pos.presentation.controller;

import com.pos.business.event.DataChangeEvent;
import com.pos.business.event.DataChangeListener;
import com.pos.business.event.LowStockEvent;
import com.pos.business.event.StockUpdatedEvent;
import com.pos.business.factory.ServiceFactory;
import com.pos.business.security.AppConfig;
import com.pos.business.service.PricingCalculator;
import com.pos.model.*;
import com.pos.presentation.navigation.SceneNavigator;
import com.pos.presentation.util.Disposable;
import com.pos.presentation.util.Ui;
import java.io.File;
import java.nio.file.Files;
import java.time.format.DateTimeFormatter;
import java.util.*;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

/**
 * Point-of-sale screen of the Cashier: product grid, cart, totals, checkout and receipt, plus the
 * list of the branch's sales transactions. It observes stock events so the grid stays current.
 */
public class CashierController implements DataChangeListener, Disposable {
    @FXML private TextField searchField, discountField;
    @FXML private HBox categoryBox;
    @FXML private FlowPane productGrid;
    @FXML private TableView<SaleItem> cartTable;
    @FXML private TableColumn<SaleItem, String> cartNameCol, cartPriceCol, cartTotalCol;
    @FXML private TableColumn<SaleItem, Number> cartQtyCol;
    @FXML private Label subtotalLabel, discountLabel, taxTitle, taxLabel, totalLabel;
    @FXML private Button checkoutButton;
    @FXML private Tab transactionsTab;
    @FXML private TableView<Sale> salesTable;
    @FXML private TableColumn<Sale, String> saleIdCol, saleDateCol, saleTotalCol;
    @FXML private TableColumn<Sale, Number> saleItemsCol;
    @FXML private TextArea receiptArea;

    private final ServiceFactory f = ServiceFactory.getInstance();
    private final PricingCalculator pricing = f.getPricingCalculator();
    private final Cashier me = (Cashier) f.getAuthService().getCurrentUser();
    private final String branch = me.getBranchCode();
    private final AppConfig cfg = AppConfig.getInstance();

    private List<Product> allProducts = new ArrayList<>();
    private Map<String, Integer> stock = new HashMap<>();
    private Category activeCategory;
    private final List<SaleItem> cart = new ArrayList<>();

    @FXML
    private void initialize() {
        Ui.column(cartNameCol, i -> i.getProduct().getName());
        cartQtyCol.setCellValueFactory(d -> new javafx.beans.property.SimpleIntegerProperty(d.getValue().getQuantity()));
        Ui.column(cartPriceCol, i -> String.format("%.2f", i.getUnitPrice()));
        Ui.column(cartTotalCol, i -> String.format("%.2f", i.getLineTotal()));
        DateTimeFormatter tf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        Ui.column(saleIdCol, Sale::getSaleId);
        Ui.column(saleDateCol, s -> s.getSaleDate().format(tf));
        saleItemsCol.setCellValueFactory(d -> new javafx.beans.property.SimpleIntegerProperty(d.getValue().getTotalQuantity()));
        Ui.column(saleTotalCol, s -> cfg.format(s.getTotalAmount()));
        salesTable.getSelectionModel().selectedItemProperty().addListener((o, a, s) ->
                receiptArea.setText(s == null ? "" : f.getReceiptService().generateReceipt(s)));
        transactionsTab.setOnSelectionChanged(e -> {
            if (transactionsTab.isSelected()) loadSales();
        });
        searchField.textProperty().addListener((o, a, b) -> renderGrid());
        discountField.textProperty().addListener((o, a, b) -> updateTotals());
        taxTitle.setText("Tax (" + trimPercent(cfg.getTaxRate() * 100) + "%)");
        f.getEventPublisher().subscribe(this);
        loadProducts();
        updateTotals();
    }

    @Override
    public void dispose() {
        f.getEventPublisher().unsubscribe(this);
    }

    /** Observer callback: refresh stock figures after any sale or stock change in this branch. */
    @Override
    public void onChange(DataChangeEvent e) {
        Platform.runLater(() -> {
            if (e instanceof StockUpdatedEvent s && branch.equals(s.getBranchCode())) {
                loadProducts();
            } else if (e instanceof LowStockEvent low) {
                String names = low.getItems().stream().map(i -> i.getProduct().getName() + " (" + i.getQuantity() + " left)")
                        .reduce((a, b) -> a + ", " + b).orElse("");
                System.out.println("[POS] Low stock: " + names);
            }
        });
    }

    private static String trimPercent(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format("%.1f", v);
    }

    private void loadProducts() {
        Ui.async(() -> {
            List<Product> products = f.getProductService().listProducts();
            Map<String, Integer> st = new HashMap<>();
            for (BranchInventory i : f.getInventoryService().getInventory(branch)) st.put(i.getProduct().getProductId(), i.getQuantity());
            return new Object[] {products, st, f.getProductService().listCategories()};
        }, r -> {
            @SuppressWarnings("unchecked") List<Product> products = (List<Product>) r[0];
            @SuppressWarnings("unchecked") Map<String, Integer> st = (Map<String, Integer>) r[1];
            @SuppressWarnings("unchecked") List<Category> cats = (List<Category>) r[2];
            allProducts = products;
            stock = st;
            buildCategoryButtons(cats);
            renderGrid();
        });
    }

    private void buildCategoryButtons(List<Category> cats) {
        ToggleGroup group = new ToggleGroup();
        categoryBox.getChildren().clear();
        categoryBox.getChildren().add(categoryButton("All", null, group));
        for (Category c : cats) categoryBox.getChildren().add(categoryButton(c.getName(), c, group));
        for (var n : categoryBox.getChildren()) {
            ToggleButton tb = (ToggleButton) n;
            if (Objects.equals(tb.getUserData(), activeCategory) || (activeCategory == null && tb.getUserData() == null)) tb.setSelected(true);
        }
    }

    private ToggleButton categoryButton(String text, Category c, ToggleGroup g) {
        ToggleButton b = new ToggleButton(text);
        b.setUserData(c);
        b.setToggleGroup(g);
        b.getStyleClass().add("category-btn");
        b.setOnAction(e -> {
            activeCategory = b.isSelected() ? c : null;
            if (!b.isSelected()) b.setSelected(true);
            renderGrid();
        });
        return b;
    }

    private void renderGrid() {
        String term = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        productGrid.getChildren().clear();
        for (Product p : allProducts) {
            if (activeCategory != null && p.getCategory().getCategoryId() != activeCategory.getCategoryId()) continue;
            if (!term.isEmpty() && !(p.getName().toLowerCase().contains(term) || p.getProductId().toLowerCase().contains(term)
                    || p.getCategory().getName().toLowerCase().contains(term))) continue;
            productGrid.getChildren().add(card(p));
        }
    }

    private VBox card(Product p) {
        int available = stock.getOrDefault(p.getProductId(), 0);
        ImageView iv = new ImageView(Ui.productImage(p.getName()));
        iv.setFitWidth(76);
        iv.setFitHeight(76);
        iv.setPreserveRatio(true);
        Label name = new Label(p.getName());
        name.setStyle("-fx-font-weight: 600; -fx-font-size: 13px;");
        name.setWrapText(true);
        name.setMaxWidth(130);
        name.setAlignment(Pos.CENTER);
        Label price = new Label(cfg.format(p.getSalePrice()));
        price.setStyle("-fx-text-fill: #059669; -fx-font-weight: 700; -fx-font-size: 15px;");
        Label st = new Label(available <= 0 ? "Out of stock" : available + " in stock");
        st.setStyle(available <= 0 ? "-fx-text-fill: #dc2626; -fx-font-size: 11px;"
                : available <= cfg.getLowStockThreshold() ? "-fx-text-fill: #d97706; -fx-font-size: 11px;" : "-fx-text-fill: #64748b; -fx-font-size: 11px;");
        VBox box = new VBox(6, iv, name, price, st);
        box.setAlignment(Pos.CENTER);
        box.setPrefSize(150, 175);
        box.getStyleClass().add("product-card");
        if (available <= 0) box.setOpacity(0.5);
        box.setOnMouseClicked(e -> addToCart(p));
        return box;
    }

    private int inCart(Product p) {
        return cart.stream().filter(i -> i.getProduct().equals(p)).mapToInt(SaleItem::getQuantity).sum();
    }

    private void addToCart(Product p) {
        int available = stock.getOrDefault(p.getProductId(), 0);
        if (inCart(p) + 1 > available) {
            Ui.showError(available <= 0 ? p.getName() + " is out of stock"
                    : "Only " + available + " of " + p.getName() + " in stock");
            return;
        }
        Optional<SaleItem> existing = cart.stream().filter(i -> i.getProduct().equals(p)).findFirst();
        if (existing.isPresent()) existing.get().setQuantity(existing.get().getQuantity() + 1);
        else cart.add(new SaleItem(p, 1, p.getSalePrice()));
        refreshCart();
    }

    private void refreshCart() {
        SaleItem sel = cartTable.getSelectionModel().getSelectedItem();
        cartTable.getItems().setAll(cart);
        if (sel != null) cartTable.getSelectionModel().select(sel);
        updateTotals();
    }

    private double discountPercent() {
        try {
            double d = Double.parseDouble(discountField.getText().trim());
            return d < 0 || d > 100 ? 0 : d;
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private void updateTotals() {
        double sub = pricing.subtotal(cart);
        double pct = discountPercent();
        double disc = pricing.discountAmount(sub, pct);
        double after = pricing.applyDiscount(sub, pct);
        subtotalLabel.setText(cfg.format(sub));
        discountLabel.setText("-" + cfg.format(disc));
        taxLabel.setText(cfg.format(pricing.calculateTax(after, cfg.getTaxRate())));
        totalLabel.setText(cfg.format(pricing.total(sub, pct, cfg.getTaxRate())));
        checkoutButton.setDisable(cart.isEmpty());
    }

    @FXML
    private void onIncrease() {
        SaleItem s = cartTable.getSelectionModel().getSelectedItem();
        if (s == null) return;
        if (s.getQuantity() + 1 > stock.getOrDefault(s.getProduct().getProductId(), 0)) {
            Ui.showError("No more stock of " + s.getProduct().getName());
            return;
        }
        s.setQuantity(s.getQuantity() + 1);
        refreshCart();
    }

    @FXML
    private void onDecrease() {
        SaleItem s = cartTable.getSelectionModel().getSelectedItem();
        if (s == null) return;
        if (s.getQuantity() <= 1) cart.remove(s); else s.setQuantity(s.getQuantity() - 1);
        refreshCart();
    }

    @FXML
    private void onRemove() {
        SaleItem s = cartTable.getSelectionModel().getSelectedItem();
        if (s != null) cart.remove(s);
        refreshCart();
    }

    @FXML
    private void onClear() {
        cart.clear();
        discountField.setText("0");
        refreshCart();
    }

    @FXML
    private void onCheckout() {
        final double pct;
        try {
            pct = Double.parseDouble(discountField.getText().trim());
        } catch (RuntimeException e) {
            Ui.showError("Discount must be a number between 0 and 100");
            return;
        }
        List<SaleItem> snapshot = new ArrayList<>();
        for (SaleItem i : cart) snapshot.add(new SaleItem(i.getProduct(), i.getQuantity(), i.getUnitPrice()));
        checkoutButton.setDisable(true);
        Ui.async(() -> f.getSaleService().checkout(snapshot, pct, me), sale -> {
            cart.clear();
            discountField.setText("0");
            refreshCart();
            showReceipt(sale);
        }, err -> {
            Ui.showError(err);
            updateTotals();
            loadProducts();
        });
    }

    private void showReceipt(Sale sale) {
        String text = f.getReceiptService().generateReceipt(sale);
        TextArea area = new TextArea(text);
        area.setEditable(false);
        area.setPrefSize(420, 420);
        area.setStyle("-fx-font-family: 'Monospaced'; -fx-font-size: 12px;");
        ButtonType save = new ButtonType("Save as file...", ButtonBar.ButtonData.LEFT);
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Sale completed");
        d.setHeaderText("Sale " + sale.getSaleId() + " completed");
        d.getDialogPane().setContent(area);
        d.getDialogPane().getButtonTypes().addAll(save, ButtonType.CLOSE);
        d.initOwner(SceneNavigator.getInstance().getStage());
        d.showAndWait().ifPresent(b -> {
            if (b == save) {
                FileChooser fc = new FileChooser();
                fc.setInitialFileName(sale.getSaleId() + ".txt");
                File file = fc.showSaveDialog(SceneNavigator.getInstance().getStage());
                if (file != null) {
                    try {
                        Files.writeString(file.toPath(), text);
                    } catch (java.io.IOException ex) {
                        Ui.showError("Could not save the receipt: " + ex.getMessage());
                    }
                }
            }
        });
    }

    private void loadSales() {
        Ui.async(() -> f.getSaleService().getSalesByBranch(branch), list -> salesTable.getItems().setAll(list));
    }
}
