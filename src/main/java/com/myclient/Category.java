package com.myclient;

public enum Category {
    HUD("HUD"),
    VISUAL("Visuals"),
    MISC("Misc"),
    MOVEMENT("Movement"),
    MACROS("Macros"),
    CFG("CFG");

    public final String title;

    Category(String title) {
        this.title = title;
    }
}
