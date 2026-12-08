package org.delcom.ifs25053proyekpbo2026springboot.framework.view.component;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import org.delcom.ifs25053proyekpbo2026springboot.framework.view.GridStyles;

/**
 * Kartu ringkasan satu metrik koleksi pengguna.
 */
public class StatCard extends Div {

    public StatCard(String label, String value) {
        addClassName(GridStyles.STAT_CARD);
        Span labelEl = new Span(label);
        labelEl.addClassName(GridStyles.STAT_LABEL);
        Span valueEl = new Span(value);
        valueEl.addClassName(GridStyles.STAT_VALUE);
        add(labelEl, valueEl);
    }
}
