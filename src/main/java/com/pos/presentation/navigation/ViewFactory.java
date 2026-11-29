package com.pos.presentation.navigation;

import com.pos.model.Role;
import java.io.IOException;
import java.net.URL;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;

/** Factory that loads screens and picks the right dashboard for a role (Factory pattern). */
public class ViewFactory {

    /** A loaded screen together with its controller. */
    public record LoadedView(Parent root, Object controller) { }

    /** Loads the FXML of a screen. */
    public LoadedView createView(ViewId id) throws IOException {
        URL url = ViewFactory.class.getResource("/com/pos/presentation/fxml/" + id.getFxml());
        if (url == null) throw new IOException("Missing view file " + id.getFxml());
        FXMLLoader loader = new FXMLLoader(url);
        Parent root = loader.load();
        return new LoadedView(root, loader.getController());
    }

    /** @return the home screen of a role */
    public ViewId dashboardFor(Role role) {
        return switch (role) {
            case SUPER_ADMIN -> ViewId.SUPER_ADMIN_DASHBOARD;
            case BRANCH_MANAGER -> ViewId.BRANCH_MANAGER_DASHBOARD;
            case DATA_ENTRY_OPERATOR -> ViewId.DATA_ENTRY_DASHBOARD;
            case CASHIER -> ViewId.CASHIER;
        };
    }

    /** Loads the dashboard that belongs to a role. */
    public Parent createView(Role role) throws IOException {
        return createView(dashboardFor(role)).root();
    }
}
