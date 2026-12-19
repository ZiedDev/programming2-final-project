package com.medicare.ui.components.form;

import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.List;

public class FormField {
    private enum Type { TEXT, PASSWORD, CHOICE, NUMBER, DATE, CHECKBOX, TEXTAREA }

    private final String key;
    private final String label;
    private final Type type;
    private List<String> options;
    private Object initialValue;
    private String placeholder;
    private boolean required;
    private boolean readOnly;

    private Control control;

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

    String getKey() {
        return key;
    }

    // Build control and validate

    Node buildNode() {
        control = createControl();
        control.setMaxWidth(Double.MAX_VALUE);

        if (type == Type.CHECKBOX) {
            return control;
        }

        Label fieldLabel = new Label(required ? label + " *" : label);
        fieldLabel.getStyleClass().add("form-label");
        return new VBox(6, fieldLabel, control);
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
                ComboBox<String> cb = new ComboBox<>();
                if (options != null) cb.getItems().setAll(options);
                if (initialValue != null) cb.setValue(initialValue.toString());
                if (placeholder != null) cb.setPromptText(placeholder);
                cb.setDisable(readOnly);
                yield cb;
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
            case CHOICE -> ((ComboBox<String>) control).getValue();
            case DATE -> ((DatePicker) control).getValue();
            case CHECKBOX -> ((CheckBox) control).isSelected();
        };
    }

    private static boolean isEmpty(Object value) {
        return value == null || (value instanceof String s && s.isBlank());
    }
}
