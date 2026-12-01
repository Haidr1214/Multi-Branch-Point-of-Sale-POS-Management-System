package com.pos.presentation.util;

import com.pos.business.exception.DatabaseUnavailableException;
import com.pos.business.exception.ServiceException;
import com.pos.presentation.navigation.SceneNavigator;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.concurrent.Task;
import javafx.scene.control.Alert;
import javafx.scene.control.TableColumn;
import javafx.scene.image.Image;

/** Small UI helpers: background execution, error dialogs, table columns and images. */
public final class Ui {
    private static final Map<String, Image> IMAGE_CACHE = new HashMap<>();

    private Ui() { }

    /**
     * Runs work on a background thread and delivers the result on the FX thread, so the window never
     * freezes. Errors are shown in a dialog (NFR-9: the app does not crash).
     */
    public static <T> void async(Supplier<T> work, Consumer<T> onSuccess) {
        async(work, onSuccess, Ui::showError);
    }

    public static <T> void async(Supplier<T> work, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() {
                return work.get();
            }
        };
        task.setOnSucceeded(e -> onSuccess.accept(task.getValue()));
        task.setOnFailed(e -> onError.accept(task.getException()));
        Thread t = new Thread(task, "pos-worker");
        t.setDaemon(true);
        t.start();
    }

    /** Converts any exception into a short message that is safe to show. */
    public static String messageOf(Throwable t) {
        if (t instanceof DatabaseUnavailableException || t instanceof ServiceException) {
            return t.getMessage();
        }
        t.printStackTrace();
        return "Something went wrong: " + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
    }

    public static void showError(Throwable t) {
        showError(messageOf(t));
    }

    public static void showError(String message) {
        runLater(() -> SceneNavigator.getInstance().showAlert(Alert.AlertType.ERROR, "Error", message));
    }

    public static void showInfo(String message) {
        runLater(() -> SceneNavigator.getInstance().showAlert(Alert.AlertType.INFORMATION, "Information", message));
    }

    public static void runLater(Runnable r) {
        if (Platform.isFxApplicationThread()) r.run();
        else Platform.runLater(r);
    }

    /** Configures a table column to show a value computed from the row. */
    public static <S, T> void column(TableColumn<S, T> col, Function<S, T> getter) {
        col.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(getter.apply(d.getValue())));
    }

    /** Parses a number from a text field value; throws a readable error for bad input. */
    public static double parseDouble(String text, String label) {
        try {
            return Double.parseDouble(text.trim());
        } catch (RuntimeException e) {
            throw new ServiceException(label + " must be a number");
        }
    }

    public static int parseInt(String text, String label) {
        try {
            return Integer.parseInt(text.trim());
        } catch (RuntimeException e) {
            throw new ServiceException(label + " must be a whole number");
        }
    }

    /** Loads a classpath image (cached); returns null if it does not exist. */
    public static Image image(String resource) {
        return IMAGE_CACHE.computeIfAbsent(resource, r -> {
            try (InputStream in = Ui.class.getResourceAsStream(r)) {
                return in == null ? null : new Image(in);
            } catch (Exception e) {
                return null;
            }
        });
    }

    /** @return an icon from {@code /com/pos/presentation/images} */
    public static Image icon(String file) {
        return image("/com/pos/presentation/images/" + file);
    }

    /** @return the picture of a product (matched by name) or a neutral placeholder */
    public static Image productImage(String productName) {
        Image img = image("/com/pos/presentation/products/" + productName + ".png");
        if (img == null) img = image("/com/pos/presentation/products/" + productName.toLowerCase() + ".png");
        return img != null ? img : icon("pos_icon.png");
    }
}
