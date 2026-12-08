package org.delcom.ifs25053proyekpbo2026springboot.framework.view.component;

import com.vaadin.flow.component.html.Span;
import org.delcom.ifs25053proyekpbo2026springboot.framework.view.GridStyles;

/**
 * Komponen teks ringkas untuk menampilkan rating 1 sampai 5.
 */
public class RatingStars extends Span {

    public RatingStars(Integer rating) {
        if (rating == null) {
            setText("Belum dinilai");
            addClassName(GridStyles.MUTED);
            return;
        }
        int safe = Math.max(1, Math.min(5, rating));
        String stars = "\u2605".repeat(safe) + "\u2606".repeat(5 - safe);
        setText(stars + " (" + safe + "/5)");
        addClassName(GridStyles.STARS);
        getElement().setAttribute("aria-label", "Rating " + safe + " dari 5");
    }
}
