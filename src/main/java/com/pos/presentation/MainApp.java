package com.pos.presentation;

import com.pos.business.factory.ServiceFactory;
import com.pos.presentation.navigation.SceneNavigator;
import com.pos.presentation.navigation.ViewId;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/** JavaFX entry point: creates the window and shows the splash screen. */
public class MainApp extends Application {

    @Override
    public void start(Stage stage) {
        Scene scene = new Scene(new StackPane(), 1280, 800);
        scene.getStylesheets().add(MainApp.class.getResource("/com/pos/presentation/css/pos-theme.css").toExternalForm());
        stage.setScene(scene);
        stage.setTitle("Multi-Branch POS Management System");
        stage.setMinWidth(1100);
        stage.setMinHeight(700);
        SceneNavigator.getInstance().init(stage);
        SceneNavigator.getInstance().navigateTo(ViewId.SPLASH);
        stage.show();
    }

    @Override
    public void stop() {
        ServiceFactory.getInstance().shutdown();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
