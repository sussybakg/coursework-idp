package org.coursework.client.ui.common;

import javafx.scene.Node;
import javafx.scene.control.Dialog;
import javafx.stage.Modality;
import javafx.stage.Window;

public final class Dialogs {
    private Dialogs() {}

    public static <T> Dialog<T> attach(Dialog<T> dialog, Node anchor) {
        var stylesheet = Dialogs.class.getResource("/org/coursework/client/review.css");
        if (stylesheet != null) dialog.getDialogPane().getStylesheets().add(stylesheet.toExternalForm());
        Window owner = anchor.getScene() == null ? null : anchor.getScene().getWindow();
        if (owner == null) return dialog;
        dialog.initOwner(owner);
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setOnShown(e -> {
            dialog.setX(owner.getX() + (owner.getWidth() - dialog.getWidth()) / 2);
            dialog.setY(owner.getY() + (owner.getHeight() - dialog.getHeight()) / 2);
        });
        return dialog;
    }
}
