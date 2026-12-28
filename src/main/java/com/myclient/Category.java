package com.myclient;

public enum Category {
    HUD("HUD"),
    VISUAL("Визуал"),
    OTHER("Прочее");

    public final String title;

    Category(String title) {
        this.title = title;
    }
}
