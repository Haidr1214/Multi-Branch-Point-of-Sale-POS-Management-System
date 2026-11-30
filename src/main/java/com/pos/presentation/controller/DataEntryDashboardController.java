package com.pos.presentation.controller;

import com.pos.business.factory.ServiceFactory;
import com.pos.model.User;
import com.pos.presentation.navigation.SceneNavigator;
import com.pos.presentation.navigation.ViewId;
import com.pos.presentation.util.Ui;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/** Home screen of a Data Entry Operator. */
public class DataEntryDashboardController {
    @FXML private Label welcomeLabel;
    @FXML private Label productLabel;
    @FXML private Label lowStockLabel;
    @FXML private Label pendingLabel;

    @FXML
    private void initialize() {
        ServiceFactory f = ServiceFactory.getInstance();
        User u = f.getAuthService().getCurrentUser();
        welcomeLabel.setText("Welcome, " + u.getName() + " (" + u.getBranchCode() + ")");
        pendingLabel.setText(String.valueOf(f.getSyncService().pendingCount()));
        Ui.async(() -> new Object[] {f.getProductService().listProducts().size(),
                f.getInventoryService().getLowStock(u.getBranchCode()).size()},
                r -> {
                    productLabel.setText(String.valueOf(r[0]));
                    lowStockLabel.setText(String.valueOf(r[1]));
                }, e -> {
                    productLabel.setText("offline");
                    lowStockLabel.setText("offline");
                });
    }

    @FXML private void onProducts() { SceneNavigator.getInstance().navigateTo(ViewId.PRODUCTS); }
    @FXML private void onVendors() { SceneNavigator.getInstance().navigateTo(ViewId.VENDORS); }
}
