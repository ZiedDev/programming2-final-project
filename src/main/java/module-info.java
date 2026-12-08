module com.github.zieddev.programming2finalproject {
    requires javafx.controls;
    requires javafx.fxml;


    opens com.github.zieddev.programming2finalproject to javafx.fxml;
    exports com.github.zieddev.programming2finalproject;
}