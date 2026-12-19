package com.medicare.ui.components;

import com.medicare.ui.theme.Accent;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

public final class TableBuilder<T> {

    // Entry point
    private final TableView<T> table;
    private TableColumn<T, ?> lastColumn;
    private final Map<TableColumn<T, ?>, Double> columnMinWidths = new LinkedHashMap<>();

    private TableBuilder(TableView<T> table) {
        this.table = table;
        this.table.getColumns().clear();
        this.table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    public static <T> TableBuilder<T> create(TableView<T> table) {
        return new TableBuilder<>(table);
    }

    // Column builders
    public TableBuilder<T> column(String header, Function<T, String> getText) {
        TableColumn<T, String> column = new TableColumn<>(header);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(getText.apply(cell.getValue())));
        table.getColumns().add(column);
        lastColumn = column;
        columnMinWidths.put(column, 100.0);
        return this;
    }

    // Pill-style badge column
    public TableBuilder<T> badge(String header, Function<T, String> getText, Function<T, Accent> getAccent) {
        return custom(header, row -> {
            Label badge = new Label(getText.apply(row));
            badge.getStyleClass().add("status-badge");

            Accent accent = getAccent.apply(row);
            if (accent != null) {
                badge.getStyleClass().add("badge-" + accent.name().toLowerCase());
            }
            return badge;
        });
    }

    public TableBuilder<T> actions(String header, List<ActionButton<T>> buttons) {
        return custom(header, row -> {
            HBox buttonRow = new HBox(6);
            buttonRow.setAlignment(Pos.CENTER_LEFT);
            for (ActionButton<T> actionButton : buttons) {
                if (Boolean.TRUE.equals(actionButton.isVisible.apply(row))) {
                    buttonRow.getChildren().add(buildButton(actionButton, row));
                }
            }
            return buttonRow;
        });
    }

    // For any column that needs a custom JavaFX Node per row
    public TableBuilder<T> custom(String header, Function<T, Node> buildNode) {
        TableColumn<T, Void> column = new TableColumn<>(header);
        column.setCellFactory(ignored -> new TableCell<>() {
            @Override
            protected void updateItem(Void ignoredItem, boolean empty) {
                super.updateItem(ignoredItem, empty);
                T row = getTableRow() == null ? null : getTableRow().getItem();
                setGraphic(empty || row == null ? null : buildNode.apply(row));
            }
        });
        table.getColumns().add(column);
        lastColumn = column;
        columnMinWidths.put(column, 100.0);
        return this;
    }

    // Sets min & preferred width on the most recently added column
    public TableBuilder<T> width(double minWidth) {
        if (lastColumn != null) {
            lastColumn.setMinWidth(minWidth);
            lastColumn.setPrefWidth(minWidth);
            columnMinWidths.put(lastColumn, minWidth);
        }
        return this;
    }

    // Enables horizontal scrolling when the table is narrower than its columns' combined minWidth
    public TableBuilder<T> scrollable() {
        double totalMinWidth = columnMinWidths.values().stream().mapToDouble(Double::doubleValue).sum() + 4;
        Runnable updatePolicy = () -> {
            double width = table.getWidth();
            if (width <= 0) {
                return;
            }
            if (width < totalMinWidth) {
                if (table.getColumnResizePolicy() != TableView.UNCONSTRAINED_RESIZE_POLICY) {
                    table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
                    columnMinWidths.forEach(TableColumn::setPrefWidth);
                }
            } else if (table.getColumnResizePolicy() != TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN) {
                table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
            }
        };

        table.widthProperty().addListener((obs, oldWidth, newWidth) -> Platform.runLater(updatePolicy));
        Platform.runLater(updatePolicy);
        return this;
    }

    // Action buttons
    public static final class ActionButton<T> {
        final Function<T, String> getText;
        final Function<T, Accent> getAccent;
        final Consumer<T> onClick;
        Function<T, Boolean> isVisible = row -> true;

        ActionButton(Function<T, String> getText, Function<T, Accent> getAccent, Consumer<T> onClick) {
            this.getText = getText;
            this.getAccent = getAccent;
            this.onClick = onClick;
        }

        // Hides this button for rows that don't match
        public ActionButton<T> showIf(Function<T, Boolean> condition) {
            this.isVisible = condition;
            return this;
        }
    }

    public static <T> ActionButton<T> button(String text, Consumer<T> onClick) {
        return new ActionButton<>(row -> text, row -> null, onClick);
    }

    public static <T> ActionButton<T> button(String text, Accent accent, Consumer<T> onClick) {
        return new ActionButton<>(row -> text, row -> accent, onClick);
    }

    // Button whose text and color flip based on a boolean check (e.g. active vs inactive)
    public static <T> ActionButton<T> toggleButton(
            Function<T, Boolean> condition,
            String trueText, Accent trueAccent,
            String falseText, Accent falseAccent,
            Consumer<T> onClick
    ) {
        return new ActionButton<>(
                row -> Boolean.TRUE.equals(condition.apply(row)) ? trueText : falseText,
                row -> Boolean.TRUE.equals(condition.apply(row)) ? trueAccent : falseAccent,
                onClick
        );
    }

    private Button buildButton(ActionButton<T> actionButton, T row) {
        Button button = new Button(actionButton.getText.apply(row));
        button.getStyleClass().add("table-action-btn");

        Accent accent = actionButton.getAccent.apply(row);
        if (accent != null) {
            button.getStyleClass().add("table-action-" + accent.name().toLowerCase());
        }

        button.setOnAction(event -> actionButton.onClick.accept(row));
        return button;
    }
}
