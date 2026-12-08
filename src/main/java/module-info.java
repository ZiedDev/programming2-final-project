module com.medicare {
    requires javafx.controls;
    requires javafx.fxml;

    opens com.medicare.ui to javafx.fxml;
    exports com.medicare;
}