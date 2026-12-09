package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.storage.FileStorage;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.DomainException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceDraft;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.PlaceUseCase;

import java.time.Clock;
import java.time.LocalDate;

/**
 * Dialog tambah atau ubah catatan tempat makan dengan input cepat minimal nama dan kategori.
 */
public class PlaceFormDialog extends Dialog {

    private final PlaceUseCase placeUseCase;
    private final FileStorage fileStorage;
    private final int actorId;
    private final Place existing;
    private final Runnable onSaved;

    private final TextField nameField = new TextField("Nama Tempat");
    private final ComboBox<PlaceCategory> categoryField = new ComboBox<>("Kategori");
    private final Select<PlaceStatus> statusField = new Select<>();
    private final Select<Integer> ratingField = new Select<>();
    private final DatePicker visitedAtField = new DatePicker("Tanggal Kunjungan");
    private final TextField areaField = new TextField("Area / Kawasan (opsional)");
    private final TextField addressField = new TextField("Alamat (opsional)");
    private final NumberField priceField = new NumberField("Perkiraan Harga per Orang, Rp (opsional)");
    private final TextField dishField = new TextField("Menu Andalan (opsional)");
    private final TextArea notesField = new TextArea("Catatan (opsional)");
    private final Checkbox favoriteField = new Checkbox("Tandai sebagai favorit");
    private final Image photoPreview = new Image();
    private final Div errorBanner = new Div();
    private final Binder<FormModel> binder = new Binder<>(FormModel.class);

    private String uploadedPhotoPath;
    private boolean clearPhoto;
    private boolean dirty;
    private boolean bypassDirtyCheck;

    public PlaceFormDialog(
            PlaceUseCase placeUseCase,
            FileStorage fileStorage,
            Clock clock,
            int actorId,
            Place existing,
            Runnable onSaved
    ) {
        this.placeUseCase = placeUseCase;
        this.fileStorage = fileStorage;
        this.actorId = actorId;
        this.existing = existing;
        this.onSaved = onSaved;

        setHeaderTitle(existing == null ? "Catat Tempat Baru" : "Ubah Catatan Tempat");
        setWidth("min(94vw, 560px)");
        setCloseOnEsc(false);
        setCloseOnOutsideClick(false);

        configureFields(LocalDate.now(clock));
        bindFields();
        if (existing != null) {
            populateExisting(existing);
        } else {
            binder.readBean(new FormModel());
            statusField.setValue(PlaceStatus.WISHLIST);
            visitedAtField.setValue(LocalDate.now(clock));
        }
        updateVisitedVisibility();
        dirty = false;
        binder.addValueChangeListener(e -> dirty = true);

        Upload upload = new Upload(UploadHandler.inMemory((meta, data) -> {
            try {
                uploadedPhotoPath = fileStorage.store(meta.fileName(), data);
                clearPhoto = false;
                dirty = true;
                photoPreview.setSrc(uploadedPhotoPath);
                photoPreview.setVisible(true);
                errorBanner.setVisible(false);
            } catch (DomainException ex) {
                errorBanner.setText(ex.getMessage());
                errorBanner.setVisible(true);
            }
        }));
        upload.setMaxFileSize(FileStorage.MAX_BYTES);
        upload.setAcceptedMimeTypes("image/jpeg", "image/png", "image/webp");
        upload.setAcceptedFileExtensions(".jpg", ".jpeg", ".png", ".webp");
        upload.setUploadButton(new Button("Unggah Foto (Maks 3 MB)"));

        Button removePhotoBtn = new Button("Hapus Foto", e -> {
            uploadedPhotoPath = null;
            clearPhoto = true;
            dirty = true;
            photoPreview.setVisible(false);
        });
        removePhotoBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        photoPreview.setWidth("100%");
        photoPreview.setAlt("Pratinjau foto tempat makan");
        photoPreview.addClassName(GridStyles.PLACE_PHOTO);
        photoPreview.setVisible(existing != null && existing.photoPath() != null);
        if (existing != null && existing.photoPath() != null) {
            photoPreview.setSrc(existing.photoPath());
        }

        errorBanner.addClassNames(GridStyles.NOTICE, GridStyles.NOTICE_ERROR);
        errorBanner.setVisible(false);

        VerticalLayout formLayout = new VerticalLayout(
                errorBanner,
                nameField,
                categoryField,
                statusField,
                new HorizontalLayout(ratingField, visitedAtField),
                new HorizontalLayout(areaField, priceField),
                dishField,
                addressField,
                notesField,
                favoriteField,
                photoPreview,
                new HorizontalLayout(upload, removePhotoBtn)
        );
        formLayout.setPadding(false);
        formLayout.setSpacing(true);
        add(formLayout);

        Button cancelBtn = new Button("Batal", e -> attemptClose());
        Button saveBtn = new Button("Simpan Tempat", e -> save());
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        getFooter().add(cancelBtn, saveBtn);
    }

    private void configureFields(LocalDate today) {
        nameField.setWidthFull();
        nameField.setRequiredIndicatorVisible(true);
        nameField.setPlaceholder("contoh: Warung Sate Pak Budi");

        categoryField.setWidthFull();
        categoryField.setItems(PlaceCategory.values());
        categoryField.setItemLabelGenerator(PlaceCategory::label);
        categoryField.setRequiredIndicatorVisible(true);

        statusField.setLabel("Status");
        statusField.setWidthFull();
        statusField.setItems(PlaceStatus.values());
        statusField.setItemLabelGenerator(PlaceStatus::label);
        statusField.addValueChangeListener(e -> updateVisitedVisibility());

        ratingField.setLabel("Rating");
        ratingField.setItems(1, 2, 3, 4, 5);
        ratingField.setItemLabelGenerator(r -> r + " Bintang");

        visitedAtField.setMax(today);
        areaField.setPlaceholder("contoh: Balige");
        priceField.setMin(1);
        priceField.setMax(Place.MAX_AVG_PRICE);
        priceField.setStep(1000);
        dishField.setWidthFull();
        addressField.setWidthFull();
        notesField.setWidthFull();
        notesField.setMaxLength(1000);
    }

    private void bindFields() {
        binder.forField(nameField)
                .asRequired("Nama tempat wajib diisi")
                .withValidator(v -> v.trim().length() <= 100, "Nama tempat maksimal 100 karakter")
                .bind(FormModel::getName, FormModel::setName);
        binder.forField(categoryField)
                .asRequired("Kategori wajib dipilih")
                .bind(FormModel::getCategory, FormModel::setCategory);
        binder.forField(statusField)
                .asRequired("Status wajib dipilih")
                .bind(FormModel::getStatus, FormModel::setStatus);
        binder.forField(ratingField)
                .withValidator(r -> statusField.getValue() != PlaceStatus.VISITED || r != null,
                        "Rating wajib dipilih jika sudah dikunjungi")
                .bind(FormModel::getRating, FormModel::setRating);
        binder.forField(visitedAtField)
                .bind(FormModel::getVisitedAt, FormModel::setVisitedAt);
        binder.forField(areaField).bind(FormModel::getArea, FormModel::setArea);
        binder.forField(addressField).bind(FormModel::getAddress, FormModel::setAddress);
        binder.forField(priceField).bind(FormModel::getAvgPrice, FormModel::setAvgPrice);
        binder.forField(dishField).bind(FormModel::getSignatureDish, FormModel::setSignatureDish);
        binder.forField(notesField).bind(FormModel::getNotes, FormModel::setNotes);
        binder.forField(favoriteField).bind(FormModel::isFavorite, FormModel::setFavorite);
    }

    private void populateExisting(Place p) {
        FormModel m = new FormModel();
        m.setName(p.name());
        m.setCategory(p.category());
        m.setStatus(p.status());
        m.setRating(p.rating());
        m.setVisitedAt(p.visitedAt());
        m.setArea(p.area() == null ? "" : p.area());
        m.setAddress(p.address() == null ? "" : p.address());
        m.setAvgPrice(p.avgPrice() == null ? null : p.avgPrice().doubleValue());
        m.setSignatureDish(p.signatureDish() == null ? "" : p.signatureDish());
        m.setNotes(p.notes());
        m.setFavorite(p.favorite());
        binder.readBean(m);
    }

    private void updateVisitedVisibility() {
        boolean visited = statusField.getValue() == PlaceStatus.VISITED;
        ratingField.setVisible(visited);
        visitedAtField.setVisible(visited);
        if (visited && ratingField.getValue() == null) {
            ratingField.setValue(4);
        }
    }

    private void attemptClose() {
        if (!dirty || bypassDirtyCheck) {
            close();
            return;
        }
        Dialog confirm = new Dialog();
        confirm.setHeaderTitle("Perubahan Belum Disimpan");
        confirm.add(new Paragraph("Perubahan pada catatan tempat ini belum disimpan. Buang perubahan?"));
        Button stay = new Button("Lanjut Mengisi", e -> confirm.close());
        Button discard = new Button("Buang Perubahan", e -> {
            bypassDirtyCheck = true;
            confirm.close();
            close();
        });
        discard.addThemeVariants(ButtonVariant.LUMO_ERROR);
        confirm.getFooter().add(stay, discard);
        confirm.open();
    }

    private void save() {
        errorBanner.setVisible(false);
        FormModel model = new FormModel();
        if (!binder.writeBeanIfValid(model)) {
            return;
        }
        Long price = model.getAvgPrice() == null ? null : Math.round(model.getAvgPrice());
        PlaceDraft draft = new PlaceDraft(
                model.getName(),
                model.getCategory(),
                model.getArea(),
                model.getAddress(),
                price,
                model.getSignatureDish(),
                model.getNotes(),
                model.getStatus(),
                model.getRating(),
                model.isFavorite(),
                model.getVisitedAt(),
                uploadedPhotoPath,
                clearPhoto
        );
        try {
            if (existing == null) {
                placeUseCase.create(actorId, draft);
            } else {
                placeUseCase.update(actorId, existing.id(), draft);
            }
            bypassDirtyCheck = true;
            close();
            onSaved.run();
        } catch (DomainException ex) {
            errorBanner.setText(ex.getMessage());
            errorBanner.setVisible(true);
        }
    }

    public static class FormModel {
        private String name = "";
        private PlaceCategory category;
        private PlaceStatus status = PlaceStatus.WISHLIST;
        private Integer rating;
        private LocalDate visitedAt;
        private String area = "";
        private String address = "";
        private Double avgPrice;
        private String signatureDish = "";
        private String notes = "";
        private boolean favorite;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public PlaceCategory getCategory() { return category; }
        public void setCategory(PlaceCategory category) { this.category = category; }
        public PlaceStatus getStatus() { return status; }
        public void setStatus(PlaceStatus status) { this.status = status; }
        public Integer getRating() { return rating; }
        public void setRating(Integer rating) { this.rating = rating; }
        public LocalDate getVisitedAt() { return visitedAt; }
        public void setVisitedAt(LocalDate visitedAt) { this.visitedAt = visitedAt; }
        public String getArea() { return area; }
        public void setArea(String area) { this.area = area; }
        public String getAddress() { return address; }
        public void setAddress(String address) { this.address = address; }
        public Double getAvgPrice() { return avgPrice; }
        public void setAvgPrice(Double avgPrice) { this.avgPrice = avgPrice; }
        public String getSignatureDish() { return signatureDish; }
        public void setSignatureDish(String signatureDish) { this.signatureDish = signatureDish; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public boolean isFavorite() { return favorite; }
        public void setFavorite(boolean favorite) { this.favorite = favorite; }
    }
}
