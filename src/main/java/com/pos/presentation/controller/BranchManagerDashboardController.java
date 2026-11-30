package com.pos.presentation.controller;

import com.pos.business.factory.ServiceFactory;
import com.pos.business.security.AppConfig;
import com.pos.model.ReportType;
import com.pos.model.User;
import com.pos.presentation.navigation.SceneNavigator;
import com.pos.presentation.navigation.ViewId;
import com.pos.presentation.util.Ui;
import java.time.LocalDate;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/** Home screen of a Branch Manager. */
public class BranchManagerDashboardController {
    @FXML private Label welcomeLabel;
    @FXML private Label revenueLabel;
    @FXML private Label lowStockLabel;
    @FXML private Label staffLabel;

    @FXML
    private void initialize() {
        ServiceFactory f = ServiceFactory.getInstance();
        User u = f.getAuthService().getCurrentUser();
        welcomeLabel.setText("Welcome, " + u.getName() + " (" + u.getBranchCode() + ")");
        Ui.async(() -> new Object[] {
                f.getReportService().generateSalesReport(u.getBranchCode(), null, LocalDate.now(), ReportType.DAILY).getTotalRevenue(),
                f.getInventoryService().getLowStock(u.getBranchCode()).size(),
                f.getUserService().listByBranch(u.getBranchCode(), null).size()
        }, r -> {
            revenueLabel.setText(AppConfig.getInstance().format((Double) r[0]));
            lowStockLabel.setText(String.valueOf(r[1]));
            staffLabel.setText(String.valueOf(r[2]));
        }, e -> Ui.showError(e));
    }

    @FXML private void onStaff() { SceneNavigator.getInstance().navigateTo(ViewId.STAFF); }
    @FXML private void onVendors() { SceneNavigator.getInstance().navigateTo(ViewId.VENDORS); }
    @FXML private void onReports() { SceneNavigator.getInstance().navigateTo(ViewId.REPORTS); }
}
