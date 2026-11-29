package com.pos.presentation.util;

import com.pos.business.factory.ServiceFactory;
import com.pos.model.User;
import com.pos.presentation.navigation.SceneNavigator;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

/**
 * Reusable header used by every screen after login: optional back button, title, the logged-in
 * user and a logout button. Declared in FXML as {@code <HeaderBar title="Products" showBack="true"/>}.
 */
public class HeaderBar extends HBox {
    private final Label title = new Label();
    private final Button back = new Button("\u2190 Dashboard");
    private final Label user = new Label();

    public HeaderBar() {
        getStyleClass().add("pos-header");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(16);
        setPadding(new Insets(14, 24, 14, 24));
        title.getStyleClass().add("title-md");
        back.getStyleClass().addAll("btn", "btn-outline");
        back.setOnAction(e -> SceneNavigator.getInstance().goHome());
        user.getStyleClass().add("body-md");
        Button logout = new Button("Logout");
        logout.getStyleClass().addAll("btn", "btn-danger");
        logout.setOnAction(e -> SceneNavigator.getInstance().logout());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        getChildren().addAll(back, title, spacer, user, logout);
        User u = ServiceFactory.getInstance().getAuthService().getCurrentUser();
        if (u != null) {
            user.setText(u.getName() + "  \u2022  " + u.getRole().getDisplayName()
                    + (u.getBranchCode() == null ? "" : "  \u2022  " + u.getBranchCode()));
        }
    }

    public String getTitle() { return title.getText(); }
    public void setTitle(String t) { title.setText(t); }

    public boolean isShowBack() { return back.isVisible(); }
    public void setShowBack(boolean show) {
        back.setVisible(show);
        back.setManaged(show);
    }
}
