package org.delcom.ifs25053proyekpbo2026springboot.framework.view.component;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.presenter.PlacePresenter;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.framework.view.GridStyles;

/**
 * Kartu ringkas satu tempat makan pada beranda dan daftar tempat.
 */
public class PlaceCard extends Div {

    public PlaceCard(
            Place place,
            PlacePresenter presenter,
            boolean readOnly,
            Runnable onOpenDetail,
            Runnable onToggleFavorite,
            Runnable onMarkVisited
    ) {
        addClassName(GridStyles.PLACE_CARD);

        Div photoWrap = new Div();
        photoWrap.addClassName(GridStyles.PLACE_PHOTO_WRAP);
        if (place.photoPath() != null) {
            Image photo = new Image(place.photoPath(), "Foto " + place.name());
            photo.addClassName(GridStyles.PLACE_PHOTO);
            photoWrap.add(photo);
        } else {
            Image placeholder = new Image("icons/empty-places.svg", "");
            placeholder.setWidth("72px");
            placeholder.setHeight("54px");
            photoWrap.add(placeholder);
        }

        Div body = new Div();
        body.addClassName(GridStyles.PLACE_BODY);

        Span statusBadge = new Span(presenter.formatStatus(place.status()));
        statusBadge.addClassNames(GridStyles.BADGE,
                place.status() == PlaceStatus.VISITED ? GridStyles.BADGE_VISITED : GridStyles.BADGE_WISHLIST);

        Button titleBtn = new Button(place.name(), e -> onOpenDetail.run());
        titleBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
        H3 heading = new H3(titleBtn);

        String metaText = presenter.formatCategory(place.category())
                + (place.area() != null ? " · " + place.area() : "");
        Span meta = new Span(metaText);
        meta.addClassName(GridStyles.MUTED);

        Span price = new Span("Harga: " + presenter.formatPrice(place.avgPrice()));
        price.addClassName(GridStyles.TABULAR);

        body.add(statusBadge, heading, meta, price, new RatingStars(place.rating()));

        HorizontalLayout actions = new HorizontalLayout();
        actions.setWidthFull();
        Button detailBtn = new Button("Lihat Detail", e -> onOpenDetail.run());
        actions.add(detailBtn);

        if (!readOnly) {
            Button favBtn = new Button(
                    place.favorite() ? VaadinIcon.HEART.create() : VaadinIcon.HEART_O.create(),
                    e -> onToggleFavorite.run()
            );
            favBtn.getElement().setAttribute("aria-label",
                    place.favorite() ? "Hapus dari favorit" : "Tandai favorit");
            actions.add(favBtn);

            if (place.status() == PlaceStatus.WISHLIST && onMarkVisited != null) {
                Button visitedBtn = new Button("Tandai Dikunjungi", e -> onMarkVisited.run());
                visitedBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
                actions.add(visitedBtn);
            }
        }
        body.add(actions);
        add(photoWrap, body);
    }
}
