module com.medicare {
    requires javafx.controls;
    requires javafx.fxml;

    requires org.kordamp.ikonli.core;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.fluentui;

    requires transitive javafx.graphics;

    opens com.medicare.ui.core to javafx.fxml;
    opens com.medicare.ui.components to javafx.fxml;
    opens com.medicare.ui.pages to javafx.fxml;
    opens com.medicare.ui.tabs.pharmacy to javafx.fxml;
    opens com.medicare.ui.tabs.patients to javafx.fxml;
    opens com.medicare.ui.tabs.doctors to javafx.fxml;
    opens com.medicare.ui.tabs.appointments to javafx.fxml;
    exports com.medicare;
}