package com.medicare.ui.components.form;

import com.medicare.ui.components.PickerButton;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

public class FormField {
    private enum Type { TEXT, PASSWORD, CHOICE, MULTI_CHOICE, SINGLE_CHOICE, NUMBER, DATE, CHECKBOX, TEXTAREA }

    private final String key;
    private final String label;
    private final Type type;
    private List<String> options;
    private Object initialValue;
    private String placeholder;
    private boolean required;
    private boolean readOnly;

    private Control control;
    private List<ToggleButton> pillButtons;
    private Node node;
    private Consumer<String> onChange;
    private boolean visible = true;

    private FormField(String key, String label, Type type) {
        this.key = key;
        this.label = label;
        this.type = type;
    }

    // Field types

    public static FormField text(String key, String label) {
        return new FormField(key, label, Type.TEXT);
    }

    public static FormField password(String key, String label) {
        return new FormField(key, label, Type.PASSWORD);
    }

    public static FormField choice(String key, String label, List<String> options) {
        FormField field = new FormField(key, label, Type.CHOICE);
        field.options = options;
        return field;
    }

    public static FormField multiChoice(String key, String label, List<String> options) {
        FormField field = new FormField(key, label, Type.MULTI_CHOICE);
        field.options = options;
        return field;
    }

    public static FormField singleChoice(String key, String label, List<String> options) {
        FormField field = new FormField(key, label, Type.SINGLE_CHOICE);
        field.options = options;
        return field;
    }

    public static FormField number(String key, String label) {
        return new FormField(key, label, Type.NUMBER);
    }

    public static FormField date(String key, String label) {
        return new FormField(key, label, Type.DATE);
    }

    public static FormField checkbox(String key, String label) {
        return new FormField(key, label, Type.CHECKBOX);
    }

    public static FormField textarea(String key, String label) {
        return new FormField(key, label, Type.TEXTAREA);
    }

    // Modifiers

    public FormField value(Object value) {
        this.initialValue = value;
        return this;
    }

    public FormField placeholder(String placeholder) {
        this.placeholder = placeholder;
        return this;
    }

    public FormField required() {
        this.required = true;
        return this;
    }

    public FormField readOnly() {
        this.readOnly = true;
        return this;
    }

    public FormField onChange(Consumer<String> onChange) {
        this.onChange = onChange;
        return this;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
        if (node != null) {
            node.setVisible(visible);
            node.setManaged(visible);
            if (node.getScene() != null && node.getScene().getWindow() != null) {
                node.getScene().getWindow().sizeToScene();
            }
        }
    }

    String getKey() {
        return key;
    }

    public Control getControl() {
        return control;
    }

    // Build control and validate

    Node buildNode() {
        Label fieldLabel = new Label(required ? label + " *" : label);
        fieldLabel.getStyleClass().add("form-label");

        if (type == Type.MULTI_CHOICE || type == Type.SINGLE_CHOICE) {
            node = new VBox(6, fieldLabel, buildPills(type == Type.SINGLE_CHOICE));
        } else {
            control = createControl();
            control.setMaxWidth(Double.MAX_VALUE);
            node = type == Type.CHECKBOX ? control : new VBox(6, fieldLabel, control);
        }

        node.setVisible(visible);
        node.setManaged(visible);
        return node;
    }

    private FlowPane buildPills(boolean singleSelect) {
        FlowPane pane = new FlowPane(6, 6);
        pillButtons = new ArrayList<>();
        ToggleGroup group = singleSelect ? new ToggleGroup() : null;
        Collection<?> selected = initialValue instanceof Collection<?> c ? c : List.of();

        if (options != null) {
            for (String option : options) {
                ToggleButton pill = new ToggleButton(option);
                pill.getStyleClass().add("form-pill");
                pill.setDisable(readOnly);
                if (singleSelect) {
                    pill.setToggleGroup(group);
                    pill.setSelected(option.equals(String.valueOf(initialValue)));
                } else {
                    pill.setSelected(selected.contains(option));
                }
                pillButtons.add(pill);
                pane.getChildren().add(pill);
            }
        }
        return pane;
    }

    private Control createControl() {
        return switch (type) {
            case TEXT, NUMBER -> {
                TextField tf = new TextField();
                if (initialValue != null) tf.setText(initialValue.toString());
                if (placeholder != null) tf.setPromptText(placeholder);
                tf.setDisable(readOnly);
                tf.setFocusTraversable(!readOnly);
                yield tf;
            }
            case PASSWORD -> {
                PasswordField pf = new PasswordField();
                if (placeholder != null) pf.setPromptText(placeholder);
                pf.setDisable(readOnly);
                pf.setFocusTraversable(!readOnly);
                yield pf;
            }
            case TEXTAREA -> {
                TextArea ta = new TextArea();
                ta.setPrefRowCount(3);
                ta.setWrapText(true);
                if (initialValue != null) ta.setText(initialValue.toString());
                if (placeholder != null) ta.setPromptText(placeholder);
                ta.setDisable(readOnly);
                ta.setFocusTraversable(!readOnly);
                yield ta;
            }
            case CHOICE -> {
                PickerButton<String> picker = new PickerButton<>();
                picker.setPlaceholder(placeholder != null ? placeholder : "Select...");
                picker.setOptions(options, value -> value == null ? "" : value);
                if (initialValue != null) picker.setSelectedValue(initialValue.toString());
                picker.setDisable(readOnly);
                if (onChange != null) {
                    picker.setOnSelect(onChange);
                }
                yield picker;
            }
            case DATE -> {
                DatePicker dp = new DatePicker();
                if (initialValue instanceof LocalDate d) dp.setValue(d);
                if (placeholder != null) dp.setPromptText(placeholder);
                dp.setDisable(readOnly);
                yield dp;
            }
            case CHECKBOX -> {
                CheckBox cb = new CheckBox(label);
                if (initialValue instanceof Boolean b) cb.setSelected(b);
                cb.setDisable(readOnly);
                yield cb;
            }
            case MULTI_CHOICE, SINGLE_CHOICE -> throw new IllegalStateException("Pills use buildPills()");
        };
    }

    // Validation

    Object readAndValidate() {
        Object value = readRawValue();

        if (required && isEmpty(value)) {
            throw new IllegalArgumentException(label + " is required.");
        }

        if (type == Type.NUMBER && value instanceof String s && !s.isBlank()) {
            try {
                return Double.parseDouble(s);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(label + " must be a valid number.");
            }
        }

        return value;
    }

    @SuppressWarnings("unchecked")
    private Object readRawValue() {
        return switch (type) {
            case TEXT, NUMBER, TEXTAREA -> ((TextInputControl) control).getText().trim();
            case PASSWORD -> ((PasswordField) control).getText(); // keep password spaces intact
            case CHOICE -> ((PickerButton<String>) control).getSelectedValue();
            case DATE -> ((DatePicker) control).getValue();
            case CHECKBOX -> ((CheckBox) control).isSelected();
            case MULTI_CHOICE -> pillButtons.stream()
                    .filter(ToggleButton::isSelected)
                    .map(ToggleButton::getText)
                    .toList();
            case SINGLE_CHOICE -> pillButtons.stream()
                    .filter(ToggleButton::isSelected)
                    .map(ToggleButton::getText)
                    .findFirst()
                    .orElse(null);
        };
    }

    private static boolean isEmpty(Object value) {
        return value == null
                || (value instanceof String s && s.isBlank())
                || (value instanceof Collection<?> c && c.isEmpty());
    }
}
