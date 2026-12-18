package com.medicare.ui.core;

import com.medicare.Main;
import javafx.fxml.FXMLLoader;

import java.io.IOException;
import java.net.URL;

public final class ComponentLoader {

    private ComponentLoader() {}

    // For pages/shell: FXML creates the root node and its fx:controller.
    public static FXMLLoader load(String fxmlPath) {
        FXMLLoader loader = createLoader(fxmlPath);

        try {
            loader.load();
            return loader;
        } catch (IOException e) {
            throw new RuntimeException("Failed to load FXML: " + fxmlPath, e);
        }
    }

    // For custom components (<fx:root>): injects FXML children and @FXML fields into `component` itself.
    public static void loadRoot(Object component, String fxmlPath) {
        FXMLLoader loader = createLoader(fxmlPath);
        loader.setRoot(component);
        loader.setController(component);

        try {
            loader.load();
        } catch (IOException e) {
            throw new RuntimeException("Failed to load component FXML: " + fxmlPath, e);
        }
    }

    // helper FXMLLOADER creator
    private static FXMLLoader createLoader(String fxmlPath) {
        URL url = Main.class.getResource(fxmlPath);

        if (url == null) {
            throw new IllegalArgumentException("FXML resource not found: " + fxmlPath);
        }

        return new FXMLLoader(url);
    }
}
