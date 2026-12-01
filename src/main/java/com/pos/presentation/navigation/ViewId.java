package com.pos.presentation.navigation;

/** Identifiers of all screens and the FXML file that defines each one. */
public enum ViewId {
    SPLASH("splash.fxml"),
    ROLE_SELECTION("role_selection.fxml"),
    LOGIN("login.fxml"),
    SUPER_ADMIN_DASHBOARD("super_admin_dashboard.fxml"),
    BRANCHES("branches.fxml"),
    MANAGER_CREATION("manager_creation.fxml"),
    STAFF("staff.fxml"),
    BRANCH_MANAGER_DASHBOARD("branch_manager_dashboard.fxml"),
    DATA_ENTRY_DASHBOARD("data_entry_dashboard.fxml"),
    PRODUCTS("products.fxml"),
    VENDORS("vendors.fxml"),
    CASHIER("cashier.fxml"),
    REPORTS("reports.fxml");

    private final String fxml;

    ViewId(String fxml) {
        this.fxml = fxml;
    }

    /** @return file name inside {@code /com/pos/presentation/fxml/} */
    public String getFxml() {
        return fxml;
    }
}
