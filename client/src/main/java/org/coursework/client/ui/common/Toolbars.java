package org.coursework.client.ui.common;

import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public final class Toolbars {
    public static final double ACTION_BUTTON_WIDTH = 120;

    private Toolbars() {}

    public static Separator vertical() {
        Separator separator = new Separator(Orientation.VERTICAL);
        separator.setPadding(new Insets(2, 4, 2, 4));
        return separator;
    }

    public static Node wrap(HBox bar) {
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(10, 16, 10, 16));
        return new VBox(bar, new Separator());
    }
}
