package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.presenter.PlacePresenter;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.framework.view.component.RatingStars;

/**
 * Dialog detail lengkap sebuah tempat makan beserta aksi ubah, hapus, dan perbesar foto.
 */
public class PlaceDetailDialog extends Dialog {

    public PlaceDetailDialog(
            Place place,
            PlacePresenter presenter,
            boolean readOnly,
            Runnable onEdit,
            Runnable onDelete,
            Runnable onMarkVisited
    ) {
        setHeaderTitle(place.name());
        setWidth("min(94vw, 540px)");
        setCloseOnEsc(true);
        setCloseOnOutsideClick(true);

        VerticalLayout body = new VerticalLayout();
        body.setPadding(false);
        body.setSpacing(true);

        if (place.photoPath() != null) {
            Image img = new Image(place.photoPath(), "Foto " + place.name());
            img.addClassName(GridStyles.PLACE_PHOTO);
            Button zoomTrigger = new Button(img, e -> new ImagePreviewDialog(place.photoPath(), place.name()).open());
            zoomTrigger.setWidthFull();
            zoomTrigger.getElement().setAttribute("aria-label", "Perbesar foto " + place.name());
            zoomTrigger.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            body.add(zoomTrigger);
        }

        Span statusBadge = new Span(presenter.formatStatus(place.status()));
        statusBadge.addClassNames(GridStyles.BADGE,
                place.status() == PlaceStatus.VISITED ? GridStyles.BADGE_VISITED : GridStyles.BADGE_WISHLIST);
        Span catBadge = new Span(presenter.formatCategory(place.category()));
        catBadge.addClassName(GridStyles.BADGE);

        HorizontalLayout badges = new HorizontalLayout(statusBadge, catBadge);
        if (place.favorite()) {
            Span fav = new Span("Favorit");
            fav.addClassNames(GridStyles.BADGE, GridStyles.BADGE_AI);
            badges.add(fav);
        }
        body.add(badges);

        body.add(new RatingStars(place.rating()));
        addDetailRow(body, "Perkiraan Harga", presenter.formatPrice(place.avgPrice()) + " (" + presenter.formatTier(place.avgPrice()) + ")");
        if (place.area() != null) {
            addDetailRow(body, "Area", place.area());
        }
        if (place.address() != null) {
            addDetailRow(body, "Alamat", place.address());
        }
        if (place.signatureDish() != null) {
            addDetailRow(body, "Menu Andalan", place.signatureDish());
        }
        if (place.visitedAt() != null) {
            addDetailRow(body, "Dikunjungi pada", presenter.formatDate(place.visitedAt()));
        }
        if (!place.notes().isBlank()) {
            addDetailRow(body, "Catatan", place.notes());
        }
        add(body);

        Button closeBtn = new Button("Tutup", e -> close());
        if (readOnly) {
            getFooter().add(closeBtn);
            return;
        }

        if (place.status() == PlaceStatus.WISHLIST && onMarkVisited != null) {
            Button markBtn = new Button("Tandai Sudah Dikunjungi", e -> {
                close();
                onMarkVisited.run();
            });
            markBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            getFooter().add(markBtn);
        }
        Button editBtn = new Button("Ubah", e -> {
            close();
            onEdit.run();
        });
        Button deleteBtn = new Button("Hapus", e -> confirmDelete(place.name(), onDelete));
        deleteBtn.addThemeVariants(ButtonVariant.LUMO_ERROR);
        getFooter().add(closeBtn, editBtn, deleteBtn);
    }

    private void confirmDelete(String name, Runnable onDelete) {
        Dialog confirm = new Dialog();
        confirm.setHeaderTitle("Hapus Catatan?");
        confirm.add(new Paragraph("Yakin ingin menghapus \"" + name + "\" dari catatanmu?"));
        Button cancel = new Button("Batal", e -> confirm.close());
        Button yes = new Button("Ya, Hapus", e -> {
            confirm.close();
            close();
            onDelete.run();
        });
        yes.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_PRIMARY);
        confirm.getFooter().add(cancel, yes);
        confirm.open();
    }

    private static void addDetailRow(VerticalLayout parent, String label, String value) {
        Div row = new Div();
        Span lbl = new Span(label + ": ");
        lbl.addClassName(GridStyles.MUTED);
        Span val = new Span(value);
        val.addClassName(GridStyles.TABULAR);
        row.add(lbl, val);
        parent.add(row);
    }
}
