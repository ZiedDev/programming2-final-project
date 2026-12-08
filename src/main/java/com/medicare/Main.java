package com.medicare;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class Main extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(Main.class.getResource("fxml/hello-view.fxml"));
        Scene scene = new Scene(loader.load(), 400, 250);
        stage.setTitle("Medicare");
        stage.setScene(scene);
        stage.show();
    }
}