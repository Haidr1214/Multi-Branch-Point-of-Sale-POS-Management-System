package com.pos.presentation.controller;

import com.pos.business.factory.ServiceFactory;
import com.pos.model.Role;
import com.pos.presentation.navigation.SceneNavigator;
import com.pos.presentation.navigation.ViewId;
import com.pos.presentation.util.Ui;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;

/** One login screen for all roles; the role chosen on the previous screen decides title and icon. */
public class LoginController {
    @FXML private ImageView roleIcon;
    @FXML private Label titleLabel;
    @FXML private Label subtitleLabel;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;

    private Role role = Role.CASHIER;

    @FXML
    private void initialize() {
        Object arg = SceneNavigator.getInstance().getArgument();
        if (arg instanceof Role r) role = r;
        titleLabel.setText(role.getDisplayName() + " Login");
        subtitleLabel.setText(role == Role.SUPER_ADMIN ? "Organization-wide access" : "Sign in to your branch account");
        String icon = switch (role) {
            case SUPER_ADMIN -> "administrator-icon.png";
            case BRANCH_MANAGER -> "manager.png";
            case DATA_ENTRY_OPERATOR -> "clerk.png";
            case CASHIER -> "cashier.png";
        };
        roleIcon.setImage(Ui.icon(icon));
        javafx.application.Platform.runLater(() -> usernameField.requestFocus());
    }

    @FXML
    private void onLogin() {
        hideError();
        String user = usernameField.getText();
        String pass = passwordField.getText();
        loginButton.setDisable(true);
        loginButton.setText("Signing in...");
        Ui.async(() -> ServiceFactory.getInstance().getAuthService().login(user, pass, role),
                u -> SceneNavigator.getInstance().goHome(),
                e -> {
                    loginButton.setDisable(false);
                    loginButton.setText("Sign in");
                    passwordField.clear();
                    showError(Ui.messageOf(e));
                });
    }

    private void showError(String msg) {
        errorLabel.setText(msg);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    @FXML
    private void onBack() {
        SceneNavigator.getInstance().navigateTo(ViewId.ROLE_SELECTION);
    }
}
