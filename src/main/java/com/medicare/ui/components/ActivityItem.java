package com.medicare.ui.components;

import com.medicare.ui.core.ComponentLoader;
import com.medicare.ui.theme.Accent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;

public class ActivityItem extends HBox {
    private static final String FXML_PATH = "fxml/components/activity_item.fxml";

    @FXML private Region dot;
    @FXML private Label titleLabel;
    @FXML private Label timeLabel;

    public ActivityItem() {
        ComponentLoader.loadRoot(this, FXML_PATH);
    }

    public ActivityItem(String title, String time, Accent accent) {
        this();
        configure(title, time, accent);
    }

    public void configure(String title, String time, Accent accent) {
        dot.getStyleClass().setAll("activity-dot", accent.styleClass());
        titleLabel.setText(title);
        timeLabel.setText(time);
    }
}
