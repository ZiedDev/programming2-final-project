package com.medicare;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class Main extends Application {
    private static final String SHELL_FXML = "fxml/core/shell.fxml";
    private static final String THEME_CSS = "styles/main.css";
    private static final String WINDOW_TITLE = "Medicare";
    private static final int WIDTH = 1024;
    private static final int HEIGHT = 720;
    private static final int MIN_WIDTH = 800;
    private static final int MIN_HEIGHT = 600;

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(Main.class.getResource(SHELL_FXML));
        Scene scene = new Scene(loader.load(), WIDTH, HEIGHT);
        String theme = Main.class.getResource(THEME_CSS).toExternalForm();
        scene.getStylesheets().add(theme);

        stage.setTitle(WINDOW_TITLE);
        stage.setMinWidth(MIN_WIDTH);
        stage.setMinHeight(MIN_HEIGHT);
        stage.setScene(scene);
        stage.show();
    }
}