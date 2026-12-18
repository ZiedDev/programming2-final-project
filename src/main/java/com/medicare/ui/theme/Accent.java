package com.medicare.ui.theme;

public enum Accent {
    BLUE("accent-blue"),
    TEAL("accent-teal"),
    GREEN("accent-green"),
    AMBER("accent-amber"),
    PURPLE("accent-purple"),
    RED("accent-red");

    private final String styleClass;

    Accent(String styleClass) {
        this.styleClass = styleClass;
    }

    public String styleClass() {
        return styleClass;
    }
}
