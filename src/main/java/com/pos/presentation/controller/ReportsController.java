package com.pos.presentation.controller;

import com.pos.business.event.DataChangeEvent;
import com.pos.business.event.DataChangeListener;
import com.pos.business.event.StockUpdatedEvent;
import com.pos.business.factory.ServiceFactory;
import com.pos.business.security.AppConfig;
import com.pos.business.service.ReportService;
import com.pos.business.service.SnapshotService;
import com.pos.model.*;
import com.pos.presentation.navigation.SceneNavigator;
import com.pos.presentation.util.Disposable;
import com.pos.presentation.util.Ui;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.FileChooser;

/**
 * Reports for Branch Managers (their branch) and the Super Admin (any branch or all): sales,
 * inventory, branch performance, and settings. Reports and settings can be saved to and restored
 * from serialized snapshot files. As an observer it refreshes the inventory table when stock changes.
 */
public class ReportsController implements DataChangeListener, Disposable {
    @FXML private TabPane tabs;
    @FXML private Tab perfTab;
    @FXML private ComboBox<ReportType> typeCombo;
    @FXML private ComboBox<Branch> branchCombo, invBranchCombo;
    @FXML private HBox branchBox, invBranchBox;
    @FXML private Label fromLabel, toLabel;
    @FXML private DatePicker fromPicker, toPicker;
    @FXML private Label revenueLabel, profitLabel, countLabel, avgLabel, periodLabel, invSummary;
    @FXML private BarChart<String, Number> salesChart, perfChart;
    @FXML private TableView<Sale> salesTable;
    @FXML private TableColumn<Sale, String> sIdCol, sDateCol, sBranchCol, sCashierCol, sTotalCol;
    @FXML private CheckBox lowOnlyCheck;
    @FXML private TableView<BranchInventory> invTable;
    @FXML private TableColumn<BranchInventory, String> iBranchCol, iIdCol, iNameCol, iCatCol, iStatusCol, iValueCol;
    @FXML private TableColumn<BranchInventory, Number> iQtyCol, iThrCol;
    @FXML private TableView<String[]> perfTable;
    @FXML private TableColumn<String[], String> pBranchCol, pCountCol, pRevenueCol, pShareCol;
    @FXML private TextField taxField, thresholdField, currencyField;

    private final ServiceFactory f = ServiceFactory.getInstance();
    private final ReportService reports = f.getReportService();
    private final SnapshotService snapshots = f.getSnapshotService();
    private final AppConfig cfg = AppConfig.getInstance();
    private final User me = f.getAuthService().getCurrentUser();
    private final boolean admin = me.getRole() == Role.SUPER_ADMIN;
    private static final Branch ALL = new Branch("", "All branches", "", null, null);

    private Report salesReport;
    private Report inventoryReport;

    @FXML
    private void initialize() {
        Ui.column(sIdCol, Sale::getSaleId);
        Ui.column(sDateCol, s -> s.getSaleDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        Ui.column(sBranchCol, Sale::getBranchCode);
        Ui.column(sCashierCol, s -> s.getCashier().getName());
        Ui.column(sTotalCol, s -> cfg.format(s.getTotalAmount()));
        Ui.column(iBranchCol, BranchInventory::getBranchCode);
        Ui.column(iIdCol, i -> i.getProduct().getProductId());
        Ui.column(iNameCol, i -> i.getProduct().getName());
        Ui.column(iCatCol, i -> i.getProduct().getCategory().getName());
        iQtyCol.setCellValueFactory(d -> new javafx.beans.property.SimpleIntegerProperty(d.getValue().getQuantity()));
        iThrCol.setCellValueFactory(d -> new javafx.beans.property.SimpleIntegerProperty(d.getValue().getLowStockThreshold()));
        Ui.column(iValueCol, i -> cfg.format(i.getStockValue()));
        Ui.column(iStatusCol, i -> !i.isInStock() ? "Out of stock" : i.isLowStock() ? "Low stock" : "OK");
        invTable.setRowFactory(t -> new TableRow<>() {
            @Override
            protected void updateItem(BranchInventory i, boolean empty) {
                super.updateItem(i, empty);
                setStyle(empty || i == null ? "" : !i.isInStock() ? "-fx-background-color: #fee2e2;"
                        : i.isLowStock() ? "-fx-background-color: #fef3c7;" : "");
            }
        });
        Ui.column(pBranchCol, r -> r[0]);
        Ui.column(pCountCol, r -> r[1]);
        Ui.column(pRevenueCol, r -> r[2]);
        Ui.column(pShareCol, r -> r[3]);
        lowOnlyCheck.selectedProperty().addListener((o, a, b) -> fillInventory());

        typeCombo.getItems().setAll(ReportType.DAILY, ReportType.WEEKLY, ReportType.MONTHLY, ReportType.CUSTOM);
        typeCombo.setValue(ReportType.MONTHLY);
        typeCombo.valueProperty().addListener((o, a, b) -> updateDateLabels());
        toPicker.setValue(LocalDate.now());
        fromPicker.setValue(LocalDate.now().minusDays(6));
        updateDateLabels();

        branchBox.setVisible(admin);
        branchBox.setManaged(admin);
        invBranchBox.setVisible(admin);
        invBranchBox.setManaged(admin);
        if (!admin) tabs.getTabs().remove(perfTab);

        f.getEventPublisher().subscribe(this);
        taxField.setText(String.valueOf(cfg.getTaxRate() * 100));
        thresholdField.setText(String.valueOf(cfg.getLowStockThreshold()));
        currencyField.setText(cfg.getCurrencySymbol());

        if (admin) {
            Ui.async(() -> f.getBranchService().listBranches(), list -> {
                for (ComboBox<Branch> c : List.of(branchCombo, invBranchCombo)) {
                    c.getItems().setAll(ALL);
                    c.getItems().addAll(list);
                    c.setValue(ALL);
                }
                onGenerateSales();
                onGenerateInventory();
                onLoadPerformance();
            });
        } else {
            onGenerateSales();
            onGenerateInventory();
        }
    }

    @Override
    public void dispose() {
        f.getEventPublisher().unsubscribe(this);
    }

    /** Observer callback: stock changed somewhere, so refresh the inventory table. */
    @Override
    public void onChange(DataChangeEvent e) {
        if (e instanceof StockUpdatedEvent) {
            javafx.application.Platform.runLater(this::onGenerateInventory);
        }
    }

    private void updateDateLabels() {
        boolean custom = typeCombo.getValue() == ReportType.CUSTOM;
        fromLabel.setVisible(custom);
        fromLabel.setManaged(custom);
        fromPicker.setVisible(custom);
        fromPicker.setManaged(custom);
        toLabel.setText(custom ? "To" : "Reference day");
    }

    private String branchOf(ComboBox<Branch> combo) {
        if (!admin) return me.getBranchCode();
        Branch b = combo.getValue();
        return b == null || b.getBranchCode().isEmpty() ? null : b.getBranchCode();
    }

    // ---------------- sales ----------------

    @FXML
    private void onGenerateSales() {
        String branch = branchOf(branchCombo);
        ReportType type = typeCombo.getValue();
        LocalDate from = fromPicker.getValue(), to = toPicker.getValue();
        Ui.async(() -> reports.generateSalesReport(branch, from, to, type), this::showSales);
    }

    private void showSales(Report r) {
        salesReport = r;
        salesTable.getItems().setAll(r.getSales());
        revenueLabel.setText(cfg.format(r.getTotalRevenue()));
        profitLabel.setText(cfg.format(r.getTotalProfit()));
        countLabel.setText(String.valueOf(r.getSales().size()));
        avgLabel.setText(cfg.format(r.getSales().isEmpty() ? 0 : r.getTotalRevenue() / r.getSales().size()));
        periodLabel.setText("Report " + r.getReportId() + "  |  " + r.getFromDate() + " to " + r.getToDate()
                + "  |  " + (r.getBranchCode() == null ? "all branches" : "branch " + r.getBranchCode())
                + "  |  generated " + r.getGeneratedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        XYChart.Series<String, Number> s = new XYChart.Series<>();
        r.getRevenueByDay().forEach((d, v) -> s.getData().add(new XYChart.Data<>(
                d.format(DateTimeFormatter.ofPattern("MM-dd")), Math.round(v * 100) / 100.0)));
        salesChart.getData().setAll(List.of(s));
    }

    @FXML
    private void onSaveReport() {
        if (salesReport == null) {
            Ui.showError("Generate a report first");
            return;
        }
        File file = chooseSave("sales-report.ser");
        if (file != null) Ui.async(() -> {
            snapshots.saveReport(salesReport, file);
            return file;
        }, x -> Ui.showInfo("Report saved to " + file.getName()));
    }

    @FXML
    private void onLoadReport() {
        File file = chooseOpen();
        if (file == null) return;
        Ui.async(() -> snapshots.loadReport(file), r -> {
            if (r.getType() == ReportType.INVENTORY) {
                inventoryReport = r;
                fillInventory();
                tabs.getSelectionModel().select(1);
            } else {
                showSales(r);
                tabs.getSelectionModel().select(0);
            }
            Ui.showInfo("Snapshot restored: " + r.getReportId());
        });
    }

    // ---------------- inventory ----------------

    @FXML
    private void onGenerateInventory() {
        String branch = branchOf(invBranchCombo);
        Ui.async(() -> reports.generateInventoryReport(branch), r -> {
            inventoryReport = r;
            fillInventory();
        });
    }

    private void fillInventory() {
        if (inventoryReport == null) return;
        List<BranchInventory> rows = new ArrayList<>(inventoryReport.getStockData());
        long low = rows.stream().filter(BranchInventory::isLowStock).count();
        double value = rows.stream().mapToDouble(BranchInventory::getStockValue).sum();
        if (lowOnlyCheck.isSelected()) rows.removeIf(i -> !i.isLowStock());
        invTable.getItems().setAll(rows);
        invSummary.setText(inventoryReport.getStockData().size() + " products  |  " + low + " low or out of stock  |  stock value "
                + cfg.format(value));
    }

    @FXML
    private void onSaveInventory() {
        if (inventoryReport == null) {
            Ui.showError("Nothing to save yet");
            return;
        }
        File file = chooseSave("inventory-report.ser");
        if (file != null) Ui.async(() -> {
            snapshots.saveReport(inventoryReport, file);
            return file;
        }, x -> Ui.showInfo("Report saved to " + file.getName()));
    }

    // ---------------- performance ----------------

    @FXML
    private void onLoadPerformance() {
        Ui.async(reports::getBranchPerformance, r -> {
            Map<String, Double> rev = r.getRevenueByBranch();
            Map<String, Integer> counts = new HashMap<>();
            r.getSales().forEach(s -> counts.merge(s.getBranchCode(), 1, Integer::sum));
            double total = rev.values().stream().mapToDouble(Double::doubleValue).sum();
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            List<String[]> rows = new ArrayList<>();
            rev.entrySet().stream().sorted(Map.Entry.<String, Double>comparingByValue().reversed()).forEach(e -> {
                series.getData().add(new XYChart.Data<>(e.getKey(), Math.round(e.getValue() * 100) / 100.0));
                rows.add(new String[] {e.getKey(), String.valueOf(counts.get(e.getKey())), cfg.format(e.getValue()),
                        String.format("%.0f%%", total == 0 ? 0 : e.getValue() / total * 100)});
            });
            perfChart.getData().setAll(List.of(series));
            perfTable.getItems().setAll(rows);
        });
    }

    // ---------------- settings ----------------

    @FXML
    private void onApplySettings() {
        try {
            double tax = Ui.parseDouble(taxField.getText(), "Tax rate") / 100.0;
            int thr = Ui.parseInt(thresholdField.getText(), "Threshold");
            if (tax < 0 || tax > 1 || thr < 0 || currencyField.getText().isBlank()) {
                Ui.showError("Tax must be 0-100 %, threshold 0 or more, and the currency symbol cannot be empty");
                return;
            }
            cfg.apply(new AppSettings(thr, tax, currencyField.getText().trim()));
            Ui.showInfo("Settings applied.");
        } catch (RuntimeException e) {
            Ui.showError(e);
        }
    }

    @FXML
    private void onSaveSettings() {
        File file = chooseSave("settings.ser");
        if (file != null) Ui.async(() -> {
            snapshots.saveSettings(cfg.toSettings(), file);
            return file;
        }, x -> Ui.showInfo("Settings saved to " + file.getName()));
    }

    @FXML
    private void onLoadSettings() {
        File file = chooseOpen();
        if (file == null) return;
        Ui.async(() -> snapshots.loadSettings(file), s -> {
            cfg.apply(s);
            taxField.setText(String.valueOf(s.getTaxRate() * 100));
            thresholdField.setText(String.valueOf(s.getLowStockThreshold()));
            currencyField.setText(s.getCurrencySymbol());
            Ui.showInfo("Settings restored.");
        });
    }

    private File chooseSave(String name) {
        FileChooser fc = new FileChooser();
        fc.setInitialFileName(name);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("POS snapshot (*.ser)", "*.ser"));
        return fc.showSaveDialog(SceneNavigator.getInstance().getStage());
    }

    private File chooseOpen() {
        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("POS snapshot (*.ser)", "*.ser"));
        return fc.showOpenDialog(SceneNavigator.getInstance().getStage());
    }
}
