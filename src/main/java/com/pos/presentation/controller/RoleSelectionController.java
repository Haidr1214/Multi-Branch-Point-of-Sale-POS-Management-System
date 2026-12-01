package com.pos.presentation.controller;

import com.pos.business.factory.ServiceFactory;
import com.pos.model.Role;
import com.pos.presentation.navigation.SceneNavigator;
import com.pos.presentation.navigation.ViewId;
import com.pos.presentation.util.Ui;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;

/** Lets the user choose which role to sign in as. */
public class RoleSelectionController {
    @FXML private Region statusDot;
    @FXML private Label statusLabel;

    @FXML
    private void initialize() {
        Ui.async(() -> ServiceFactory.getInstance().getConnectivityService().isDatabaseReachable(), online -> {
            statusDot.setStyle("-fx-min-width: 10px; -fx-min-height: 10px; -fx-max-width: 10px; -fx-max-height: 10px; "
                    + "-fx-background-radius: 5px; -fx-background-color: " + (online ? "#10b981" : "#ef4444") + ";");
            statusLabel.setText(online ? "Database connected" : "Database offline - sign in is unavailable until it is back");
        }, e -> statusLabel.setText("Could not check the database"));
    }

    private void choose(Role role) {
        SceneNavigator.getInstance().navigateTo(ViewId.LOGIN, role);
    }

    @FXML private void onAdmin() { choose(Role.SUPER_ADMIN); }
    @FXML private void onManager() { choose(Role.BRANCH_MANAGER); }
    @FXML private void onOperator() { choose(Role.DATA_ENTRY_OPERATOR); }
    @FXML private void onCashier() { choose(Role.CASHIER); }

    @FXML
    private void onExit() {
        Platform.exit();
    }
}
