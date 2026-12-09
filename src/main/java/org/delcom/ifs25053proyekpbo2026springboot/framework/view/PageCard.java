package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

/**
 * Kontainer kartu serbaguna untuk mengelompokkan konten halaman.
 */
public class PageCard extends VerticalLayout {

    public PageCard(Component... children) {
        addClassName(GridStyles.CARD);
        setPadding(false);
        setSpacing(true);
        setWidthFull();
        setDefaultHorizontalComponentAlignment(Alignment.STRETCH);
        add(children);
    }
}
