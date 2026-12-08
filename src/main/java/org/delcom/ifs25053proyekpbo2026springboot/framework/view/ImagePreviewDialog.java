package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

/**
 * Dialog pratinjau foto ukuran penuh yang dapat ditutup dengan tombol atau Escape.
 */
public class ImagePreviewDialog extends Dialog {

    public ImagePreviewDialog(String photoPath, String placeName) {
        setHeaderTitle("Foto " + placeName);
        setCloseOnEsc(true);
        setCloseOnOutsideClick(true);

        Image image = new Image(photoPath, "Foto tempat makan " + placeName);
        image.addClassName(GridStyles.ZOOM_IMAGE);

        Button closeBtn = new Button("Tutup", e -> close());
        VerticalLayout content = new VerticalLayout(image, closeBtn);
        content.setPadding(false);
        content.setDefaultHorizontalComponentAlignment(FlexComponent.Alignment.CENTER);
        add(content);
    }
}
