package org.delcom.ifs25053proyekpbo2026springboot.framework.view.component;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import org.delcom.ifs25053proyekpbo2026springboot.framework.view.GridStyles;

/**
 * Tampilan kondisi kosong yang menjelaskan penyebab dan aksi lanjutan.
 */
public class EmptyState extends Div {

    public EmptyState(String iconPath, String title, String description, String actionText, Runnable action) {
        addClassName(GridStyles.EMPTY_STATE);

        Image img = new Image(iconPath, "");
        img.setWidth("96px");
        img.setHeight("72px");

        H3 heading = new H3(title);
        Paragraph body = new Paragraph(description);
        body.addClassName(GridStyles.MUTED);

        add(img, heading, body);
        if (actionText != null && action != null) {
            Button cta = new Button(actionText, e -> action.run());
            cta.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            add(cta);
        }
    }
}
