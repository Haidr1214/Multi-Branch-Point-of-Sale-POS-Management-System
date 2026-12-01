package com.pos.presentation.controller;

import com.pos.business.factory.ServiceFactory;
import com.pos.model.Branch;
import com.pos.model.Role;
import com.pos.model.User;
import com.pos.presentation.navigation.SceneNavigator;
import com.pos.presentation.util.Ui;
import javafx.fxml.FXML;
import javafx.scene.control.*;

/** Creates Branch Managers and moves existing managers between branches (Super Admin). */
public class ManagerCreationController {
    @FXML private TextField nameField, usernameField, emailField, salaryField;
    @FXML private PasswordField passwordField;
    @FXML private ComboBox<Branch> branchCombo, reassignCombo;
    @FXML private TableView<User> managerTable;
    @FXML private TableColumn<User, String> nameCol, userCol, emailCol, branchCol;

    private final ServiceFactory f = ServiceFactory.getInstance();

    @FXML
    private void initialize() {
        Ui.column(nameCol, User::getName);
        Ui.column(userCol, User::getUsername);
        Ui.column(emailCol, User::getEmail);
        Ui.column(branchCol, User::getBranchCode);
        salaryField.setText("0");
        refresh();
    }

    private void refresh() {
        Ui.async(() -> new Object[] {f.getBranchService().listBranches(), f.getUserService().listAll()}, r -> {
            @SuppressWarnings("unchecked")
            var branches = (java.util.List<Branch>) r[0];
            @SuppressWarnings("unchecked")
            var users = (java.util.List<User>) r[1];
            var active = branches.stream().filter(Branch::isActive).toList();
            branchCombo.getItems().setAll(active);
            reassignCombo.getItems().setAll(active);
            managerTable.getItems().setAll(users.stream().filter(u -> u.getRole() == Role.BRANCH_MANAGER).toList());
        });
    }

    @FXML
    private void onCreate() {
        Branch b = branchCombo.getValue();
        String name = nameField.getText(), user = usernameField.getText(), email = emailField.getText();
        String pass = passwordField.getText();
        Ui.async(() -> {
            double salary = Ui.parseDouble(salaryField.getText(), "Salary");
            if (b == null) throw new com.pos.business.exception.ValidationException("Choose a branch");
            return f.getUserService().createUser(Role.BRANCH_MANAGER, user, name, email, pass, b.getBranchCode(), salary);
        }, created -> {
            for (TextInputControl c : new TextInputControl[] {nameField, usernameField, emailField, passwordField}) c.clear();
            salaryField.setText("0");
            Ui.showInfo("Manager " + created.getUsername() + " created for " + created.getBranchCode());
            refresh();
        });
    }

    @FXML
    private void onReassign() {
        User m = managerTable.getSelectionModel().getSelectedItem();
        Branch b = reassignCombo.getValue();
        if (m == null || b == null) {
            Ui.showError("Select a manager and a target branch");
            return;
        }
        Ui.async(() -> {
            f.getBranchService().assignManager(b.getBranchCode(), m.getUsername());
            return null;
        }, x -> refresh());
    }

    @FXML
    private void onDelete() {
        User m = managerTable.getSelectionModel().getSelectedItem();
        if (m == null) {
            Ui.showError("Select a manager first");
            return;
        }
        if (!SceneNavigator.getInstance().confirm("Delete manager", "Delete " + m.getName() + "?")) return;
        Ui.async(() -> {
            f.getUserService().deleteUser(m.getUsername());
            return null;
        }, x -> refresh());
    }
}
