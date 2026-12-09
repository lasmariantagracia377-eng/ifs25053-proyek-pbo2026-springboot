package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.presenter.PlacePresenter;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.storage.FileStorage;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.DomainException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.SampleGenerationResult;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.PlaceUseCase;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.SamplePlaceUseCase;

import java.time.Clock;
import java.time.LocalDate;

/**
 * Helper bersama untuk dialog tambah, ubah, detail, hapus, dan tandai dikunjungi pada tempat makan.
 */
public final class PlaceUiActions {

    private PlaceUiActions() {
    }

    public static void openForm(
            PlaceUseCase placeUseCase,
            FileStorage fileStorage,
            Clock clock,
            int actorId,
            Place existing,
            Runnable onChanged
    ) {
        new PlaceFormDialog(placeUseCase, fileStorage, clock, actorId, existing, () -> {
            Notification.show(existing == null ? "Tempat makan ditambahkan" : "Catatan diperbarui",
                    3000, Notification.Position.TOP_CENTER);
            onChanged.run();
        }).open();
    }

    public static void generateSamples(
            SamplePlaceUseCase samplePlaceUseCase,
            int actorId,
            Runnable onChanged
    ) {
        try {
            SampleGenerationResult result = samplePlaceUseCase.generateSamples(actorId);
            Notification.show(result.notice(), 4000, Notification.Position.TOP_CENTER);
            onChanged.run();
        } catch (DomainException ex) {
            Notification.show(ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
        }
    }

    public static void openDetail(
            Place place,
            PlacePresenter presenter,
            PlaceUseCase placeUseCase,
            FileStorage fileStorage,
            Clock clock,
            int actorId,
            boolean readOnly,
            Runnable onChanged
    ) {
        new PlaceDetailDialog(
                place,
                presenter,
                readOnly,
                () -> openForm(placeUseCase, fileStorage, clock, actorId, place, onChanged),
                () -> {
                    try {
                        placeUseCase.delete(actorId, place.id());
                        Notification.show("Tempat makan dihapus", 3000, Notification.Position.TOP_CENTER);
                        onChanged.run();
                    } catch (DomainException ex) {
                        Notification.show(ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
                    }
                },
                () -> openMarkVisitedDialog(placeUseCase, clock, actorId, place, onChanged)
        ).open();
    }

    public static void openMarkVisitedDialog(
            PlaceUseCase placeUseCase,
            Clock clock,
            int actorId,
            Place place,
            Runnable onChanged
    ) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Tandai Sudah Dikunjungi: " + place.name());

        Select<Integer> rating = new Select<>();
        rating.setLabel("Rating");
        rating.setItems(1, 2, 3, 4, 5);
        rating.setItemLabelGenerator(r -> r + " Bintang");
        rating.setValue(4);
        rating.setWidthFull();

        LocalDate today = LocalDate.now(clock);
        DatePicker visitedAt = new DatePicker("Tanggal Kunjungan");
        visitedAt.setMax(today);
        visitedAt.setValue(today);
        visitedAt.setWidthFull();

        VerticalLayout content = new VerticalLayout(rating, visitedAt);
        content.setPadding(false);
        dialog.add(content);

        Button cancel = new Button("Batal", e -> dialog.close());
        Button save = new Button("Simpan Kunjungan", e -> {
            try {
                placeUseCase.markVisited(actorId, place.id(), rating.getValue(), visitedAt.getValue());
                dialog.close();
                Notification.show("Ditandai sudah dikunjungi", 3000, Notification.Position.TOP_CENTER);
                onChanged.run();
            } catch (DomainException ex) {
                Notification.show(ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(cancel, save);
        dialog.open();
    }

    public static void toggleFavorite(PlaceUseCase placeUseCase, int actorId, int placeId, Runnable onChanged) {
        try {
            placeUseCase.toggleFavorite(actorId, placeId);
            onChanged.run();
        } catch (DomainException ex) {
            Notification.show(ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
        }
    }
}
