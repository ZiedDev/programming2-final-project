package com.medicare.ui.components;

import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.ComponentLoader;
import com.medicare.ui.core.PageController;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

public class TabView extends VBox {
    private static final String FXML_PATH = "fxml/components/tab_view.fxml";

    @FXML private HBox tabBar;
    @FXML private StackPane contentPane;

    private final Map<String, TabEntry> tabs = new LinkedHashMap<>();
    private AppContext context;
    private TabEntry activeTab;
    private Consumer<String> onTabChanged;
    private Consumer<PageController> onTabLoaded;

    public TabView() {
        ComponentLoader.loadRoot(this, FXML_PATH);
    }

    // Setup
    public TabView addTab(String tabId, String label, String fxmlPath) {
        if (tabs.containsKey(tabId)) {
            throw new IllegalArgumentException("Duplicate tab id: " + tabId);
        }

        Label titleLabel = new Label(label);
        Label badgeLabel = new Label();
        badgeLabel.getStyleClass().add("tab-badge");
        badgeLabel.setVisible(false);
        badgeLabel.setManaged(false);

        HBox buttonContent = new HBox(6, titleLabel, badgeLabel);
        buttonContent.setAlignment(Pos.CENTER_LEFT);

        Button tabButton = new Button();
        tabButton.setGraphic(buttonContent);
        tabButton.getStyleClass().add("tab-btn");
        tabButton.setOnAction(event -> select(tabId));

        tabs.put(tabId, new TabEntry(tabId, fxmlPath, tabButton, badgeLabel));
        tabBar.getChildren().add(tabButton);
        return this;
    }

    public TabView onTabChanged(Consumer<String> listener) {
        this.onTabChanged = listener;
        return this;
    }

    public TabView onTabLoaded(Consumer<PageController> listener) {
        this.onTabLoaded = listener;
        return this;
    }

    public void init(AppContext context) {
        this.context = context;
        if (activeTab == null && !tabs.isEmpty()) {
            // Load first tab without double-calling onShow()
            selectTab(tabs.keySet().iterator().next(), false);
        }
    }

    // Tab switching & refresh
    public void select(String tabId) {
        selectTab(tabId, true);
    }

    public void refreshActive() {
        if (activeTab != null && activeTab.controller != null) {
            activeTab.controller.onShow();
        }
    }

    public void setBadge(String tabId, int count) {
        TabEntry entry = tabs.get(tabId);
        if (entry == null) return;

        boolean hasCount = count > 0;
        entry.badgeLabel.setText(hasCount ? String.valueOf(count) : "");
        entry.badgeLabel.setVisible(hasCount);
        entry.badgeLabel.setManaged(hasCount);
    }

    public void setTabVisible(String tabId, boolean visible) {
        TabEntry entry = tabs.get(tabId);
        if (entry == null) return;

        entry.button.setVisible(visible);
        entry.button.setManaged(visible);

        // If the currently open tab was hidden, switch to the first visible tab
        if (!visible && entry == activeTab) {
            for (TabEntry candidate : tabs.values()) {
                if (candidate.button.isVisible()) {
                    selectTab(candidate.tabId, true);
                    break;
                }
            }
        }
    }

    private void selectTab(String tabId, boolean notifyShow) {
        TabEntry nextTab = tabs.get(tabId);
        if (nextTab == null || nextTab == activeTab) return;

        if (activeTab != null) {
            activeTab.button.getStyleClass().remove("tab-btn-active");
        }

        // Lazy-load FXML on first open
        if (nextTab.view == null) {
            FXMLLoader loader = ComponentLoader.load(nextTab.fxmlPath);
            nextTab.view = loader.getRoot();
            if (loader.getController() instanceof PageController pageController) {
                nextTab.controller = pageController;
                if (context != null) {
                    nextTab.controller.onInit(context);
                }
                if (onTabLoaded != null) {
                    onTabLoaded.accept(nextTab.controller);
                }
            }
        }

        activeTab = nextTab;
        activeTab.button.getStyleClass().add("tab-btn-active");
        contentPane.getChildren().setAll(activeTab.view);

        if (notifyShow && activeTab.controller != null) {
            activeTab.controller.onShow();
        }
        if (onTabChanged != null) {
            onTabChanged.accept(tabId);
        }
    }

    private static class TabEntry {
        @SuppressWarnings("unused")
        final String tabId;
        final String fxmlPath;
        final Button button;
        final Label badgeLabel;
        Node view;
        PageController controller;

        TabEntry(String tabId, String fxmlPath, Button button, Label badgeLabel) {
            this.tabId = tabId;
            this.fxmlPath = fxmlPath;
            this.button = button;
            this.badgeLabel = badgeLabel;
        }
    }
}
