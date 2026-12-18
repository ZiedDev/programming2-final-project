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
    @FXML private Label unitLabel;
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

    public void setValue(String value) {
        valueLabel.setText(value);
    }

    public void setData(String value, String subtitle) {
        setData(value, null, subtitle);
    }

    public void setData(String value, String unit, String subtitle) {
        valueLabel.setText(value);
        subtitleLabel.setText(subtitle);

        boolean hasUnit = unit != null && !unit.isBlank();
        unitLabel.setText(hasUnit ? unit : "");
        unitLabel.setVisible(hasUnit);
        unitLabel.setManaged(hasUnit);
    }
}
