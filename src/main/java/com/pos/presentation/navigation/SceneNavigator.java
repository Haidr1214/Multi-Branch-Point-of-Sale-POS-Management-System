package com.pos.presentation.navigation;

import com.pos.business.factory.ServiceFactory;
import com.pos.model.User;
import com.pos.presentation.util.Disposable;
import java.io.IOException;
import java.util.Optional;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

/** Swaps the root of the single application scene, and shows alerts and confirmations. */
public final class SceneNavigator {
    private static final SceneNavigator INSTANCE = new SceneNavigator();

    private final ViewFactory viewFactory = new ViewFactory();
    private Stage stage;
    private Object currentController;
    private Object argument;

    private SceneNavigator() { }

    public static SceneNavigator getInstance() { return INSTANCE; }

    /** Binds the navigator to the main window. */
    public void init(Stage stage) {
        this.stage = stage;
    }

    public Stage getStage() { return stage; }

    /** @return the argument passed to the screen being opened (valid while its controller initializes) */
    public Object getArgument() { return argument; }

    public void navigateTo(ViewId id) {
        navigateTo(id, null);
    }

    /** Opens a screen and hands it an optional argument. */
    public void navigateTo(ViewId id, Object arg) {
        if (currentController instanceof Disposable d) d.dispose();
        this.argument = arg;
        try {
            ViewFactory.LoadedView view = viewFactory.createView(id);
            currentController = view.controller();
            Scene scene = stage.getScene();
            scene.setRoot(view.root());
        } catch (IOException | RuntimeException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Navigation error", "Could not open the screen: " + e.getMessage());
        } finally {
            this.argument = null;
        }
    }

    /** Opens the dashboard of the logged-in user, or the role selection if nobody is logged in. */
    public void goHome() {
        User u = ServiceFactory.getInstance().getAuthService().getCurrentUser();
        navigateTo(u == null ? ViewId.ROLE_SELECTION : viewFactory.dashboardFor(u.getRole()));
    }

    /** Ends the session and returns to the role selection. */
    public void logout() {
        ServiceFactory.getInstance().getAuthService().logout();
        navigateTo(ViewId.ROLE_SELECTION);
    }

    public void showAlert(Alert.AlertType type, String title, String message) {
        Alert a = new Alert(type, message, ButtonType.OK);
        a.setTitle(title);
        a.setHeaderText(null);
        if (stage != null) a.initOwner(stage);
        a.showAndWait();
    }

    /** @return true if the user pressed OK */
    public boolean confirm(String title, String message) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.OK, ButtonType.CANCEL);
        a.setTitle(title);
        a.setHeaderText(null);
        if (stage != null) a.initOwner(stage);
        Optional<ButtonType> r = a.showAndWait();
        return r.isPresent() && r.get() == ButtonType.OK;
    }
}
