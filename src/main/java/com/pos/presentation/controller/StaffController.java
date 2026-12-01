package com.pos.presentation.controller;

import com.pos.business.factory.ServiceFactory;
import com.pos.business.service.UserService;
import com.pos.model.Branch;
import com.pos.model.Role;
import com.pos.model.User;
import com.pos.presentation.navigation.SceneNavigator;
import com.pos.presentation.util.Ui;
import java.util.List;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Staff screen. A Branch Manager sees and edits the Cashiers and Data Entry Operators of their
 * branch; the Super Admin sees every account and can filter by branch.
 */
public class StaffController {
    @FXML private ComboBox<Branch> filterCombo, branchCombo;
    @FXML private ComboBox<Role> roleCombo;
    @FXML private HBox filterBox;
    @FXML private VBox branchBox;
    @FXML private TableView<User> userTable;
    @FXML private TableColumn<User, String> nameCol, userCol, roleCol, emailCol, branchCol;
    @FXML private TableColumn<User, Number> salaryCol;
    @FXML private TextField nameField, usernameField, emailField, salaryField;
    @FXML private PasswordField passwordField;
    @FXML private Label formTitle;
    @FXML private Button addButton, updateButton, passButton, deleteButton;
    @FXML private com.pos.presentation.util.HeaderBar header;

    private final ServiceFactory f = ServiceFactory.getInstance();
    private final UserService users = f.getUserService();
    private User me;
    private boolean admin;

    @FXML
    private void initialize() {
        me = f.getAuthService().getCurrentUser();
        admin = me.getRole() == Role.SUPER_ADMIN;
        header.setTitle(admin ? "User Accounts" : "Staff of " + me.getBranchCode());
        Ui.column(nameCol, User::getName);
        Ui.column(userCol, User::getUsername);
        Ui.column(roleCol, u -> u.getRole().getDisplayName());
        Ui.column(emailCol, User::getEmail);
        Ui.column(branchCol, User::getBranchCode);
        salaryCol.setCellValueFactory(d -> new javafx.beans.property.SimpleDoubleProperty(d.getValue().getSalary()));
        roleCombo.getItems().setAll(admin ? List.of(Role.BRANCH_MANAGER, Role.CASHIER, Role.DATA_ENTRY_OPERATOR)
                : List.of(Role.CASHIER, Role.DATA_ENTRY_OPERATOR));
        roleCombo.getSelectionModel().select(admin ? Role.BRANCH_MANAGER : Role.CASHIER);
        salaryField.setText("0");
        filterBox.setVisible(admin);
        filterBox.setManaged(admin);
        branchBox.setVisible(admin);
        branchBox.setManaged(admin);
        userTable.getSelectionModel().selectedItemProperty().addListener((o, old, u) -> {
            if (u != null) edit(u);
        });
        if (admin) {
            Ui.async(() -> f.getBranchService().listBranches(), list -> {
                branchCombo.getItems().setAll(list);
                Branch all = new Branch("", "All branches", "", null, null);
                filterCombo.getItems().setAll(all);
                filterCombo.getItems().addAll(list);
                filterCombo.getSelectionModel().select(all);
                filterCombo.valueProperty().addListener((ob, a, b) -> refresh());
                refresh();
            });
        } else {
            refresh();
        }
    }

    private void refresh() {
        Branch filter = filterCombo.getValue();
        Ui.async(() -> (!admin || filter == null || filter.getBranchCode().isEmpty())
                        ? (admin ? users.listAll() : users.listByBranch(me.getBranchCode(), null))
                        : users.listByBranch(filter.getBranchCode(), null),
                list -> userTable.getItems().setAll(list));
    }

    private void edit(User u) {
        formTitle.setText("Edit " + u.getUsername());
        roleCombo.setValue(u.getRole());
        roleCombo.setDisable(true);
        nameField.setText(u.getName());
        usernameField.setText(u.getUsername());
        usernameField.setDisable(true);
        emailField.setText(u.getEmail());
        salaryField.setText(String.valueOf(u.getSalary()));
        passwordField.clear();
        passwordField.setDisable(true);
        if (admin) branchCombo.getItems().stream().filter(b -> b.getBranchCode().equals(u.getBranchCode()))
                .findFirst().ifPresent(branchCombo::setValue);
        branchCombo.setDisable(true);
        addButton.setDisable(true);
        updateButton.setDisable(false);
        passButton.setDisable(false);
        deleteButton.setDisable(false);
    }

    @FXML
    private void onClear() {
        userTable.getSelectionModel().clearSelection();
        formTitle.setText("Add staff member");
        roleCombo.setDisable(false);
        usernameField.setDisable(false);
        passwordField.setDisable(false);
        branchCombo.setDisable(false);
        for (TextInputControl c : new TextInputControl[] {nameField, usernameField, emailField, passwordField}) c.clear();
        salaryField.setText("0");
        addButton.setDisable(false);
        updateButton.setDisable(true);
        passButton.setDisable(true);
        deleteButton.setDisable(true);
    }

    @FXML
    private void onAdd() {
        Role role = roleCombo.getValue();
        Branch b = branchCombo.getValue();
        String name = nameField.getText(), user = usernameField.getText(), email = emailField.getText();
        String pass = passwordField.getText();
        Ui.async(() -> {
            double salary = Ui.parseDouble(salaryField.getText(), "Salary");
            String branch = admin ? (b == null ? null : b.getBranchCode()) : me.getBranchCode();
            return users.createUser(role, user, name, email, pass, branch, salary);
        }, created -> {
            onClear();
            refresh();
        });
    }

    @FXML
    private void onUpdate() {
        User sel = userTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        String name = nameField.getText(), email = emailField.getText();
        Ui.async(() -> {
            User u = com.pos.business.factory.UserFactory.create(sel.getRole(), sel.getUsername(), name, email,
                    sel.getPasswordHash(), sel.getBranchCode(), Ui.parseDouble(salaryField.getText(), "Salary"));
            users.updateUser(u);
            return null;
        }, x -> {
            onClear();
            refresh();
        });
    }

    @FXML
    private void onResetPassword() {
        User sel = userTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        TextInputDialog d = new TextInputDialog();
        d.setTitle("Reset password");
        d.setHeaderText(null);
        d.setContentText("New password for " + sel.getUsername() + ":");
        d.initOwner(SceneNavigator.getInstance().getStage());
        d.showAndWait().ifPresent(pw -> Ui.async(() -> {
            users.changePassword(sel.getUsername(), pw);
            return null;
        }, x -> Ui.showInfo("Password updated")));
    }

    @FXML
    private void onDelete() {
        User sel = userTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        if (!SceneNavigator.getInstance().confirm("Delete user", "Delete " + sel.getName() + " (" + sel.getUsername() + ")?")) return;
        Ui.async(() -> {
            users.deleteUser(sel.getUsername());
            return null;
        }, x -> {
            onClear();
            refresh();
        });
    }
}
