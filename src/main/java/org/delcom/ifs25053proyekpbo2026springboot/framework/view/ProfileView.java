package org.delcom.ifs25053proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.server.streams.UploadHandler;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.storage.FileStorage;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.DomainException;
import org.delcom.ifs25053proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.UserUseCase;

/**
 * Halaman profil pengguna untuk memperbarui nama, foto profil, dan password.
 */
@Route(value = "profile", layout = MainLayout.class)
@PageTitle("Profil Saya - JajanKu")
public class ProfileView extends Div implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final UserUseCase userUseCase;
    private final FileStorage fileStorage;

    private final Image avatarImage = new Image("icons/favicon.svg", "Foto profil");
    private final Span usernameBadge = new Span();
    private final TextField fullNameField = new TextField("Nama Lengkap");
    private final Div profileError = new Div();

    private final PasswordField currentPassField = new PasswordField("Password Lama");
    private final PasswordField newPassField = new PasswordField("Password Baru");
    private final Div passwordError = new Div();

    private String pendingPhotoPath;
    private boolean clearPhoto;

    public ProfileView(AuthSession authSession, UserUseCase userUseCase, FileStorage fileStorage) {
        this.authSession = authSession;
        this.userUseCase = userUseCase;
        this.fileStorage = fileStorage;

        addClassName(GridStyles.PAGE);
        getElement().setAttribute("role", "main");
        
        H1 title = new H1("Profil Saya");
        avatarImage.addClassName(GridStyles.AVATAR);
        avatarImage.setWidth("64px");
        avatarImage.setHeight("64px");

        usernameBadge.addClassName(GridStyles.BADGE);
        HorizontalLayout headerRow = new HorizontalLayout(avatarImage, usernameBadge);
        headerRow.setDefaultVerticalComponentAlignment(com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment.CENTER);

        fullNameField.setWidthFull();
        profileError.addClassNames(GridStyles.NOTICE, GridStyles.NOTICE_ERROR);
        profileError.setVisible(false);

        Upload photoUpload = new Upload(UploadHandler.inMemory((meta, data) -> {
            try {
                pendingPhotoPath = fileStorage.store(meta.fileName(), data);
                clearPhoto = false;
                avatarImage.setSrc(pendingPhotoPath);
                profileError.setVisible(false);
            } catch (DomainException ex) {
                profileError.setText(ex.getMessage());
                profileError.setVisible(true);
            }
        }));
        photoUpload.setMaxFileSize(FileStorage.MAX_BYTES);
        photoUpload.setAcceptedMimeTypes("image/jpeg", "image/png", "image/webp");
        photoUpload.setAcceptedFileExtensions(".jpg", ".jpeg", ".png", ".webp");
        photoUpload.setUploadButton(new Button("Pilih Foto Profil (Maks 3 MB)"));

        Button clearPhotoBtn = new Button("Hapus Foto", e -> {
            pendingPhotoPath = null;
            clearPhoto = true;
            avatarImage.setSrc("icons/favicon.svg");
        });
        clearPhotoBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        Button saveProfileBtn = new Button("Simpan Profil", e -> saveProfile());
        saveProfileBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        PageCard profileCard = new PageCard(
                new H2("Informasi Akun"),
                headerRow,
                profileError,
                fullNameField,
                photoUpload,
                new HorizontalLayout(saveProfileBtn, clearPhotoBtn)
        );

        currentPassField.setWidthFull();
        newPassField.setWidthFull();
        passwordError.addClassNames(GridStyles.NOTICE, GridStyles.NOTICE_ERROR);
        passwordError.setVisible(false);

        Button savePasswordBtn = new Button("Ganti Password", e -> changePassword());
        savePasswordBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        PageCard passwordCard = new PageCard(
                new H2("Keamanan Password"),
                passwordError,
                currentPassField,
                newPassField,
                savePasswordBtn
        );

        add(title, profileCard, passwordCard);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        authSession.getCurrentUser().ifPresent(this::bindUser);
    }

    private void bindUser(User user) {
        usernameBadge.setText("@" + user.username() + " (" + user.role().label() + ")");
        fullNameField.setValue(user.fullName());
        pendingPhotoPath = null;
        clearPhoto = false;
        avatarImage.setSrc(user.photoPath() != null ? user.photoPath() : "icons/favicon.svg");
    }

    private void saveProfile() {
        profileError.setVisible(false);
        User current = authSession.getCurrentUser().orElse(null);
        if (current == null) {
            return;
        }
        try {
            User saved = userUseCase.updateProfile(current.id(), fullNameField.getValue(), pendingPhotoPath, clearPhoto);
            bindUser(saved);
            Notification.show("Profil berhasil diperbarui", 3000, Notification.Position.TOP_CENTER);
        } catch (DomainException ex) {
            profileError.setText(ex.getMessage());
            profileError.setVisible(true);
        }
    }

    private void changePassword() {
        passwordError.setVisible(false);
        User current = authSession.getCurrentUser().orElse(null);
        if (current == null) {
            return;
        }
        try {
            userUseCase.changePassword(current.id(), currentPassField.getValue(), newPassField.getValue());
            currentPassField.clear();
            newPassField.clear();
            Notification.show("Password berhasil diperbarui", 3000, Notification.Position.TOP_CENTER);
        } catch (DomainException ex) {
            passwordError.setText(ex.getMessage());
            passwordError.setVisible(true);
        }
    }
}
