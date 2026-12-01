package com.pos.presentation.controller;

import com.pos.business.factory.ServiceFactory;
import com.pos.presentation.navigation.SceneNavigator;
import com.pos.presentation.navigation.ViewId;
import com.pos.presentation.util.Ui;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.util.Duration;

/** Startup screen: prepares the database and shows the connection status before the role selection. */
public class SplashController {
    @FXML private Label statusLabel;
    @FXML private ProgressBar progress;
    @FXML private HBox retryBox;

    @FXML
    private void initialize() {
        connect();
    }

    private void connect() {
        retryBox.setVisible(false);
        retryBox.setManaged(false);
        progress.setProgress(ProgressBar.INDETERMINATE_PROGRESS);
        statusLabel.setText("Connecting to the database...");
        Ui.async(() -> ServiceFactory.getInstance().bootstrap(), result -> {
            progress.setProgress(1.0);
            if (result.databaseOnline()) {
                statusLabel.setText(result.message());
                PauseTransition p = new PauseTransition(Duration.millis(700));
                p.setOnFinished(e -> SceneNavigator.getInstance().navigateTo(ViewId.ROLE_SELECTION));
                p.play();
            } else {
                statusLabel.setText("Database is offline.\n" + result.message());
                retryBox.setVisible(true);
                retryBox.setManaged(true);
            }
        });
    }

    @FXML
    private void onRetry() {
        connect();
    }

    @FXML
    private void onContinue() {
        SceneNavigator.getInstance().navigateTo(ViewId.ROLE_SELECTION);
    }
}
