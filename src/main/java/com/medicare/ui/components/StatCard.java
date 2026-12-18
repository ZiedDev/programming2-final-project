package com.medicare.ui.components;

import com.medicare.ui.core.ComponentLoader;
import com.medicare.ui.theme.Accent;
import com.medicare.ui.theme.AppIcon;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

public class StatCard extends VBox {
    private static final String FXML_PATH = "fxml/components/stat_card.fxml";

    @FXML private StackPane iconBox;
    @FXML private Label titleLabel;
    @FXML private Label valueLabel;
    @FXML private Label subtitleLabel;

    public StatCard() {
        ComponentLoader.loadRoot(this, FXML_PATH);
    }

    public void configure(String title, AppIcon icon, Accent accent, String defaultValue) {
        titleLabel.setText(title);
        iconBox.getStyleClass().setAll("stat-icon", accent.styleClass());
        iconBox.getChildren().setAll(icon.size(18).color(Color.WHITE));
        valueLabel.setText(defaultValue);
    }

    public void setData(String value, String subtitle) {
        valueLabel.setText(value);
        subtitleLabel.setText(subtitle);
    }
}
