package com.medicare.ui.components.form;

import com.medicare.Main;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class FormBuilder {

    public interface SubmitHandler {
        void handle(FormValues values) throws Exception;
    }

    private final String title;
    private String message;
    private final List<FormField> fields = new ArrayList<>();
    private final List<Node> rows = new ArrayList<>();
    private String submitText = "Save";
    private SubmitHandler submitHandler;

    private FormBuilder(String title) {
        this.title = title;
    }

    public static FormBuilder create(String title) {
        return new FormBuilder(title);
    }

    public FormBuilder message(String message) {
        this.message = message;
        return this;
    }

    public FormBuilder add(FormField field) {
        fields.add(field);
        rows.add(field.buildNode());
        return this;
    }

    // Places any number of fields side by side at equal width
    public FormBuilder row(FormField... rowFields) {
        if (rowFields == null || rowFields.length == 0) return this;

        HBox row = new HBox(12);
        for (FormField field : rowFields) {
            fields.add(field);

            Node node = field.buildNode();
            if (node instanceof Region region) {
                region.setPrefWidth(0);
                region.setMaxWidth(Double.MAX_VALUE);
            }
            HBox.setHgrow(node, Priority.ALWAYS);

            row.getChildren().add(node);
        }
        rows.add(row);

        return this;
    }

    public FormBuilder submitText(String submitText) {
        this.submitText = submitText;
        return this;
    }

    public FormBuilder onSubmit(SubmitHandler submitHandler) {
        this.submitHandler = submitHandler;
        return this;
    }

    public void show(Window owner) {
        VBox root = new VBox(14);
        root.getStyleClass().add("form-dialog");

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("section-title");
        root.getChildren().add(titleLabel);

        if (message != null && !message.isBlank()) {
            Label messageLabel = new Label(message);
            messageLabel.getStyleClass().add("muted-text");
            messageLabel.setWrapText(true);
            root.getChildren().add(messageLabel);
        }

        root.getChildren().addAll(rows);

        Label errorLabel = new Label();
        errorLabel.getStyleClass().add("form-error");
        errorLabel.setWrapText(true);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        root.getChildren().add(errorLabel);

        Stage stage = new Stage();
        stage.setTitle(title);
        stage.initOwner(owner);
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setResizable(false);

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("secondary-button");
        cancelBtn.setOnAction(e -> stage.close());

        Button submitBtn = new Button(submitText);
        submitBtn.getStyleClass().add("primary-button");
        submitBtn.setDefaultButton(true);
        submitBtn.setOnAction(e -> handleSubmit(stage, errorLabel));

        HBox footer = new HBox(8, cancelBtn, submitBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);
        root.getChildren().add(footer);

        Scene scene = new Scene(root);
        scene.getStylesheets().add(Main.class.getResource("styles/main.css").toExternalForm());
        stage.setScene(scene);
        stage.show();
    }

    // Validates fields, runs submitHandler, and only closes if nothing throws
    private void handleSubmit(Stage stage, Label errorLabel) {
        try {
            Map<String, Object> map = new LinkedHashMap<>();
            for (FormField field : fields) {
                map.put(field.getKey(), field.readAndValidate());
            }

            if (submitHandler != null) {
                submitHandler.handle(new FormValues(map));
            }
            stage.close();
        } catch (Exception e) {
            errorLabel.setText(e.getMessage() != null ? e.getMessage() : "Something went wrong.");
            errorLabel.setVisible(true);
            errorLabel.setManaged(true);
        }
    }
}
