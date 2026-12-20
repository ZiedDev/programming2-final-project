package com.medicare.ui.components;

import com.medicare.ui.theme.AppIcon;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Popup;
import javafx.stage.Screen;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

public class PickerButton<T> extends Button {
    private static final double MAX_DROPDOWN_HEIGHT = 240;

    private final Label valueLabel = new Label();
    private final HBox content;
    private final Popup popup = new Popup();
    private final VBox optionsBox = new VBox(2);
    private final ScrollPane scrollPane = new ScrollPane(optionsBox);

    private List<T> items = List.of();
    private Function<T, String> labelFn = String::valueOf;
    private T selected;
    private String placeholder = "Select...";
    private Consumer<T> onSelect;

    public PickerButton() {
        getStyleClass().add("picker-button");
        setContentDisplay(ContentDisplay.GRAPHIC_ONLY);

        // Pin the chevron icon to the far right edge and let long labels ellipsize cleanly
        valueLabel.setMinWidth(0);
        valueLabel.setTextOverrun(OverrunStyle.ELLIPSIS);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        content = new HBox(8, valueLabel, spacer, AppIcon.CHEVRON_DOWN.size(14).color(Color.web("#64748B")));
        content.setAlignment(Pos.CENTER_LEFT);
        setGraphic(content);

        // Keep graphic content matched to the button's inner width so the chevron stays right-aligned
        widthProperty().addListener((obs, oldW, newW) -> syncContentWidth(newW.doubleValue()));

        // Use a scrollable Popup so long lists cap cleanly instead of overflowing the screen
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setMaxHeight(MAX_DROPDOWN_HEIGHT);
        // Include "root" so CSS color variables in main.css resolve inside the detached Popup
        scrollPane.getStyleClass().addAll("root", "picker-popup");
        optionsBox.getStyleClass().add("picker-options");

        popup.setAutoHide(true);
        popup.getContent().add(scrollPane);

        updateText();
        setOnAction(event -> showPopup());
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
        updateText();
    }

    public void setOptions(List<T> items, Function<T, String> labelFn) {
        this.items = items == null ? List.of() : items;
        this.labelFn = labelFn;
        updateText();
    }

    public void setSelectedValue(T value) {
        this.selected = value;
        updateText();
    }

    public T getSelectedValue() {
        return selected;
    }

    public void setOnSelect(Consumer<T> onSelect) {
        this.onSelect = onSelect;
    }

    private void updateText() {
        boolean hasNullOption = items.stream().anyMatch(Objects::isNull);
        valueLabel.setText(selected == null && !hasNullOption ? placeholder : labelFn.apply(selected));
    }

    private void showPopup() {
        if (popup.isShowing()) {
            popup.hide();
            return;
        }

        optionsBox.getChildren().clear();
        if (items.isEmpty()) {
            Label emptyLabel = new Label("No options");
            emptyLabel.getStyleClass().add("picker-empty-label");
            optionsBox.getChildren().add(emptyLabel);
        } else {
            for (T item : items) {
                boolean isSelected = Objects.equals(item, selected);
                Button optionButton = new Button(labelFn.apply(item));
                optionButton.setMaxWidth(Double.MAX_VALUE);
                optionButton.getStyleClass().add("picker-option");
                if (isSelected) {
                    optionButton.getStyleClass().add("picker-option-selected");
                }
                optionButton.setOnAction(event -> {
                    T prev = selected;
                    selected = item;
                    updateText();
                    popup.hide();
                    if (!Objects.equals(prev, item) && onSelect != null) {
                        onSelect.accept(item);
                    }
                });
                optionsBox.getChildren().add(optionButton);
            }
        }

        if (getScene() != null && scrollPane.getStylesheets().isEmpty()) {
            scrollPane.getStylesheets().setAll(getScene().getStylesheets());
        }

        double width = Math.max(getWidth(), 140);
        scrollPane.setPrefWidth(width);
        scrollPane.setMinWidth(width);
        scrollPane.setMaxWidth(width);

        Bounds bounds = localToScreen(getBoundsInLocal());
        if (bounds != null) {
            optionsBox.applyCss();
            optionsBox.layout();
            double estimatedHeight = Math.min(MAX_DROPDOWN_HEIGHT, Math.max(40, optionsBox.prefHeight(width) + 10));
            Rectangle2D screenBounds = Screen.getScreensForRectangle(bounds.getMinX(), bounds.getMinY(), bounds.getWidth(), bounds.getHeight())
                    .stream()
                    .findFirst()
                    .map(Screen::getVisualBounds)
                    .orElse(Screen.getPrimary().getVisualBounds());

            double y = bounds.getMaxY() + 4;
            // Open above the button when there isn't enough room below
            if (y + estimatedHeight > screenBounds.getMaxY() && bounds.getMinY() - estimatedHeight - 4 >= screenBounds.getMinY()) {
                y = bounds.getMinY() - estimatedHeight - 4;
            }
            popup.show(this, bounds.getMinX(), y);
        }
    }

    private void syncContentWidth(double buttonWidth) {
        double innerWidth = buttonWidth - getInsets().getLeft() - getInsets().getRight() - 2;
        if (innerWidth > 0) {
            content.setMinWidth(0);
            content.setPrefWidth(innerWidth);
            content.setMaxWidth(innerWidth);
        }
    }
}
