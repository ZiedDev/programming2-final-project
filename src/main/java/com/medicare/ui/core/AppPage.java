package com.medicare.ui.core;

import javafx.scene.layout.VBox;

public abstract class AppPage extends VBox {
    protected final AppContext context;

    protected AppPage(AppContext context) {
        this.context = context;
    }

    public void onShow() {}
}