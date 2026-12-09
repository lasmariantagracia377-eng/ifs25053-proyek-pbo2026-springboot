package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.presenter.PlacePresenter;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.storage.FileStorage;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Occasion;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Recommendation;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationMode;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationSource;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.DomainException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationItem;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationRequest;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationResult;
import org.delcom.ifs25053proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25053proyekpbo2026springboot.framework.view.component.EmptyState;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.PlaceUseCase;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.RecommendationUseCase;
import org.springframework.beans.factory.annotation.Value;

import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Halaman rekomendasi tempat makan dua mode dengan fallback lokal, pratinjau data AI, dan riwayat.
 */
@Route(value = "recommendations", layout = MainLayout.class)
@PageTitle("Rekomendasi - JajanKu")
public class RecommendationView extends Div implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final RecommendationUseCase recommendationUseCase;
    private final PlaceUseCase placeUseCase;
    private final PlacePresenter presenter;
    private final FileStorage fileStorage;
    private final Clock clock;
    private final int dailyQuota;

    private final Select<RecommendationMode> modeField = new Select<>();
    private final Select<Occasion> occasionField = new Select<>();
    private final NumberField maxBudgetField = new NumberField("Batas Anggaran, Rp (opsional)");
    private final TextField areaField = new TextField("Area yang Diinginkan (opsional)");
    private final TextArea extraNoteField = new TextArea("Catatan Tambahan (opsional, maks 200 karakter)");
    private final Span quotaBadge = new Span();
    private final Div resultHost = new Div();
    private final Div historyHost = new Div();

    public RecommendationView(
            AuthSession authSession,
            RecommendationUseCase recommendationUseCase,
            PlaceUseCase placeUseCase,
            PlacePresenter presenter,
            FileStorage fileStorage,
            Clock clock,
            @Value("${jajanku.ai.daily-quota:10}") int dailyQuota
    ) {
        this.authSession = authSession;
        this.recommendationUseCase = recommendationUseCase;
        this.placeUseCase = placeUseCase;
        this.presenter = presenter;
        this.fileStorage = fileStorage;
        this.clock = clock;
        this.dailyQuota = dailyQuota;

        addClassName(GridStyles.PAGE);
        getElement().setAttribute("role", "main");
        configureForm();

        Button askBtn = new Button("Cari Rekomendasi", e -> generate());
        askBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button previewBtn = new Button("Lihat data yang dikirim ke AI", e -> openPayloadPreview());

        HorizontalLayout actions = new HorizontalLayout(askBtn, previewBtn);
        actions.setWrap(true);

        PageCard formCard = new PageCard(
                new H1("Rekomendasi Makan Hari Ini"),
                quotaBadge,
                new HorizontalLayout(modeField, occasionField),
                new HorizontalLayout(maxBudgetField, areaField),
                extraNoteField,
                actions
        );

        resultHost.setWidthFull();
        historyHost.setWidthFull();
        add(formCard, resultHost, historyHost);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        refreshQuotaAndHistory();
    }

    private void configureForm() {
        modeField.setLabel("Sumber Pilihan");
        modeField.setItems(RecommendationMode.values());
        modeField.setItemLabelGenerator(RecommendationMode::label);
        modeField.setValue(RecommendationMode.FROM_COLLECTION);

        occasionField.setLabel("Situasi Makan");
        occasionField.setItems(Occasion.values());
        occasionField.setItemLabelGenerator(Occasion::label);
        occasionField.setValue(Occasion.MAKAN_SIANG);

        maxBudgetField.setMin(1000);
        maxBudgetField.setStep(5000);
        areaField.setPlaceholder("contoh: Balige");
        extraNoteField.setWidthFull();
        extraNoteField.setMaxLength(200);
        extraNoteField.setPlaceholder("contoh: pengen yang berkuah hangat");
        quotaBadge.addClassNames(GridStyles.BADGE, GridStyles.TABULAR);
    }

    private RecommendationRequest buildRequest() {
        Long budget = maxBudgetField.getValue() == null ? null : Math.round(maxBudgetField.getValue());
        return new RecommendationRequest(
                modeField.getValue(),
                occasionField.getValue(),
                budget,
                areaField.getValue(),
                extraNoteField.getValue()
        );
    }

    private void generate() {
        resultHost.removeAll();
        User user = authSession.getCurrentUser().orElse(null);
        if (user == null) {
            return;
        }
        try {
            RecommendationResult result = recommendationUseCase.generate(user.id(), buildRequest());
            renderResult(user.id(), result);
            refreshQuotaAndHistory();
        } catch (DomainException ex) {
            Div err = new Div();
            err.addClassNames(GridStyles.NOTICE, GridStyles.NOTICE_ERROR);
            err.setText(ex.getMessage());
            resultHost.add(err);
        }
    }

    private void renderResult(int userId, RecommendationResult result) {
        PageCard card = new PageCard();
        Span sourceBadge = new Span("Sumber: " + result.source().label());
        sourceBadge.addClassNames(GridStyles.BADGE,
                result.source() == RecommendationSource.AI ? GridStyles.BADGE_AI : GridStyles.BADGE_LOCAL);
        card.add(new H2("Hasil Rekomendasi"), sourceBadge);

        if (result.notice() != null && !result.notice().isBlank()) {
            Div notice = new Div();
            notice.addClassNames(GridStyles.NOTICE, GridStyles.NOTICE_WARNING);
            notice.setText(result.notice());
            card.add(notice);
        }

        if (result.items().isEmpty()) {
            card.add(new EmptyState(
                    "icons/empty-reco.svg",
                    "Belum ada rekomendasi untuk ditampilkan",
                    "Catat minimal satu tempat makan agar mode Dari Catatanku bisa memilihkan untukmu.",
                    "Buka Daftar Tempat",
                    () -> getUI().ifPresent(ui -> ui.navigate("places"))
            ));
        } else {
            for (RecommendationItem item : result.items()) {
                card.add(renderItemBox(userId, item));
            }
        }
        resultHost.add(card);
    }

    private Div renderItemBox(int userId, RecommendationItem item) {
        Div box = new Div();
        box.addClassName(GridStyles.SUBTLE_PANEL);
        H3 itemTitle = new H3(item.title());
        Paragraph reason = new Paragraph(item.reason());
        box.add(itemTitle, reason);

        if (item.placeId() != null) {
            Button openDetail = new Button("Lihat Detail Tempat", e -> openPlaceById(userId, item.placeId()));
            box.add(openDetail);
        }
        if (item.searchQuery() != null && !item.searchQuery().isBlank()) {
            HorizontalLayout row = new HorizontalLayout();
            row.setDefaultVerticalComponentAlignment(com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment.CENTER);
            Span querySpan = new Span("Kata kunci: " + item.searchQuery());
            querySpan.addClassName(GridStyles.MUTED);
            Button copyBtn = new Button("Salin Kata Kunci", e -> {
                getElement().executeJs("navigator.clipboard?.writeText($0)", item.searchQuery());
                Notification.show("Kata kunci disalin: " + item.searchQuery(), 2500, Notification.Position.TOP_CENTER);
            });
            row.add(querySpan, copyBtn);
            box.add(row);
        }
        return box;
    }

    private void openPlaceById(int userId, int placeId) {
        try {
            Place place = placeUseCase.getById(userId, placeId);
            PlaceUiActions.openDetail(place, presenter, placeUseCase, fileStorage, clock, userId, false,
                    this::refreshQuotaAndHistory);
        } catch (DomainException ex) {
            Notification.show(ex.getMessage(), 3500, Notification.Position.TOP_CENTER);
        }
    }

    private void openPayloadPreview() {
        User user = authSession.getCurrentUser().orElse(null);
        if (user == null) {
            return;
        }
        try {
            String preview = recommendationUseCase.previewAiPayload(user.id(), buildRequest());
            Dialog dialog = new Dialog();
            dialog.setHeaderTitle("Data yang Dikirim ke AI");
            dialog.setWidth("min(94vw, 620px)");
            Paragraph note = new Paragraph(
                    "Hanya data kuliner berikut yang dikirim. Username, password, alamat lengkap, dan foto tidak dikirim.");
            note.addClassName(GridStyles.MUTED);
            Pre pre = new Pre(preview);
            pre.getStyle().set("white-space", "pre-wrap").set("max-height", "55vh").set("overflow", "auto");
            dialog.add(new VerticalLayout(note, pre));
            dialog.getFooter().add(new Button("Tutup", e -> dialog.close()));
            dialog.open();
        } catch (DomainException ex) {
            Notification.show(ex.getMessage(), 3500, Notification.Position.TOP_CENTER);
        }
    }

    private void refreshQuotaAndHistory() {
        historyHost.removeAll();
        User user = authSession.getCurrentUser().orElse(null);
        if (user == null) {
            return;
        }
        int remaining = recommendationUseCase.getRemainingQuota(user.id());
        quotaBadge.setText("Sisa kuota AI hari ini: " + remaining + " / " + dailyQuota);

        List<Recommendation> history = recommendationUseCase.getHistory(user.id(), 18);
        if (history.isEmpty()) {
            historyHost.add(new EmptyState(
                    "icons/empty-reco.svg",
                    "Belum ada riwayat rekomendasi",
                    "Pilih situasi makan lalu tekan Cari Rekomendasi untuk menyimpan saran pertamamu.",
                    null,
                    null
            ));
            return;
        }

        Map<String, List<Recommendation>> grouped = new LinkedHashMap<>();
        for (Recommendation rec : history) {
            grouped.computeIfAbsent(rec.generationId(), k -> new ArrayList<>()).add(rec);
        }

        PageCard historyCard = new PageCard(new H2("Riwayat Rekomendasi"));
        for (List<Recommendation> group : grouped.values()) {
            Recommendation first = group.getFirst();
            Div groupBox = new Div();
            groupBox.addClassName(GridStyles.SUBTLE_PANEL);
            Span meta = new Span(first.mode().label() + " · " + first.source().label()
                    + " · " + presenter.formatDateTime(first.createdAt()));
            meta.addClassName(GridStyles.MUTED);
            groupBox.add(meta);
            for (Recommendation rec : group) {
                Paragraph line = new Paragraph(rec.title() + ": " + rec.reason());
                groupBox.add(line);
            }
            historyCard.add(groupBox);
        }
        historyHost.add(historyCard);
    }
}
