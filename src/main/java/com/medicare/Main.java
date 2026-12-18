package com.medicare;

import com.medicare.ui.core.ComponentLoader;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {
    private static final String SHELL_FXML = "fxml/core/shell.fxml";
    private static final String THEME_CSS = "styles/main.css";
    private static final String WINDOW_TITLE = "Medicare";
    private static final int WIDTH = 1024;
    private static final int HEIGHT = 720;
    private static final int MIN_WIDTH = 800;
    private static final int MIN_HEIGHT = 600;

    @Override
    public void start(Stage stage) {
        Scene scene = new Scene(ComponentLoader.load(SHELL_FXML).getRoot(), WIDTH, HEIGHT);
        scene.getStylesheets().add(Main.class.getResource(THEME_CSS).toExternalForm());

        stage.setTitle(WINDOW_TITLE);
        stage.setMinWidth(MIN_WIDTH);
        stage.setMinHeight(MIN_HEIGHT);
        stage.setScene(scene);
        stage.show();
    }
}
