package com.pos.presentation.controller;

import com.pos.business.factory.ServiceFactory;
import com.pos.model.Branch;
import com.pos.presentation.navigation.SceneNavigator;
import com.pos.presentation.navigation.ViewId;
import com.pos.presentation.util.Ui;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/** Home screen of the Super Admin. */
public class SuperAdminDashboardController {
    @FXML private Label welcomeLabel;
    @FXML private Label branchCount;
    @FXML private Label staffCount;
    @FXML private Label revenueLabel;

    @FXML
    private void initialize() {
        ServiceFactory f = ServiceFactory.getInstance();
        welcomeLabel.setText("Welcome, " + f.getAuthService().getCurrentUser().getName());
        Ui.async(() -> {
            var branches = f.getBranchService().listBranches();
            long active = branches.stream().filter(Branch::isActive).count();
            int users = f.getUserService().listAll().size();
            double revenue = f.getReportService().getBranchPerformance().getTotalRevenue();
            return new Object[] {active + " / " + branches.size(), String.valueOf(users),
                    com.pos.business.security.AppConfig.getInstance().format(revenue)};
        }, r -> {
            branchCount.setText((String) r[0]);
            staffCount.setText((String) r[1]);
            revenueLabel.setText((String) r[2]);
        }, e -> Ui.showError(e));
    }

    @FXML private void onBranches() { SceneNavigator.getInstance().navigateTo(ViewId.BRANCHES); }
    @FXML private void onManagers() { SceneNavigator.getInstance().navigateTo(ViewId.MANAGER_CREATION); }
    @FXML private void onUsers() { SceneNavigator.getInstance().navigateTo(ViewId.STAFF); }
    @FXML private void onReports() { SceneNavigator.getInstance().navigateTo(ViewId.REPORTS); }
}
