package com.medicare.ui.core;

public abstract class PageController {
    protected AppContext context;

    public void onInit(AppContext context) {
        this.context = context;
    }

    public void onShow() {
    }

    public void onHide() {
    }
}