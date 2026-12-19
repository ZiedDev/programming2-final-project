package com.medicare.ui.components;

import com.medicare.ui.theme.AppIcon;
import javafx.geometry.Side;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.paint.Color;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

public class PickerButton<T> extends Button {
    private final ContextMenu menu = new ContextMenu();
    private List<T> items = List.of();
    private Function<T, String> labelFn = String::valueOf;
    private T selected;
    private String placeholder = "Select...";
    private Consumer<T> onSelect;

    public PickerButton() {
        getStyleClass().add("picker-button");
        setContentDisplay(ContentDisplay.RIGHT);
        setGraphicTextGap(8);
        setGraphic(AppIcon.CHEVRON_DOWN.size(14).color(Color.web("#64748B")));
        setText(placeholder);
        setOnAction(e -> showMenu());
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

    public void setOnSelect(Consumer<T> onSelect) {
        this.onSelect = onSelect;
    }

    private void updateText() {
        boolean hasNullOption = items.stream().anyMatch(Objects::isNull);
        setText(selected == null && !hasNullOption ? placeholder : labelFn.apply(selected));
    }

    private void showMenu() {
        if (menu.isShowing()) {
            menu.hide();
            return;
        }
        menu.getItems().clear();
        if (items.isEmpty()) {
            MenuItem empty = new MenuItem("No options");
            empty.setDisable(true);
            menu.getItems().add(empty);
        } else {
            for (T item : items) {
                String label = labelFn.apply(item);
                MenuItem mi = new MenuItem(Objects.equals(item, selected) ? "✓ " + label : label);
                mi.setOnAction(e -> {
                    T prev = selected;
                    selected = item;
                    updateText();
                    if (!Objects.equals(prev, item) && onSelect != null) {
                        onSelect.accept(item);
                    }
                });
                menu.getItems().add(mi);
            }
        }
        menu.show(this, Side.BOTTOM, 0, 4);
    }
}
