package note_api.user;

import note_api.auth.AuthServerClient;
import note_api.common.constants.DelYn;
import note_api.file.FileService;
import note_api.file.FileStore;
import note_api.file.StoredFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @TempDir
    Path dir;

    @Mock
    private AuthServerClient authServerClient;

    @Mock
    private SysUserProfileRepository sysUserProfileRepository;

    @Mock
    private SysMailSignatureRepository sysMailSignatureRepository;

    @Mock
    private FileService fileService;

    @Test
    void saveAndRead_writeFileAndStorePath() {
        AccountService service = new AccountService(
                authServerClient,
                sysUserProfileRepository,
                sysMailSignatureRepository,
                new FileStore(dir.toString()),
                fileService);
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject("sk4cks").build();
        when(sysUserProfileRepository.findByUserIdAndDelYn("sk4cks", DelYn.N))
                .thenReturn(Optional.of(new SysUserProfile(3L, 7L)));
        when(fileService.findActive(7L)).thenReturn(
                Optional.of(new StoredFile(1L, 7L, "profile-image/sk4cks.jpg", "face.png", "image/jpeg", 3)));
        when(fileService.replaceActive(7L, "profile-image/sk4cks.jpg", "face.png", "image/jpeg", 3, 3L))
                .thenReturn("");

        service.saveProfile(jwt, new ProfileImageSaveRequest(
                "data:image/jpeg;base64,aaaa", "face.png", false));

        assertThat(dir.resolve("profile-image/sk4cks.jpg")).isRegularFile();
        assertThat(service.getProfileImage(jwt)).isEqualTo("data:image/jpeg;base64,aaaa");
        verify(fileService).replaceActive(7L, "profile-image/sk4cks.jpg", "face.png", "image/jpeg", 3, 3L);
    }

    @Test
    void savePassword_asksAuthServer() {
        AccountService service = new AccountService(
                authServerClient,
                sysUserProfileRepository,
                sysMailSignatureRepository,
                new FileStore(dir.toString()),
                fileService);
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject("sk4cks").build();

        service.savePassword(jwt, new AccountPasswordSaveRequest("old-pass1!", "new-pass1!"));

        verify(authServerClient).changePassword("sk4cks", "old-pass1!", "new-pass1!");
    }

    @Test
    void checkPassword_asksAuthServer() {
        AccountService service = new AccountService(
                authServerClient,
                sysUserProfileRepository,
                sysMailSignatureRepository,
                new FileStore(dir.toString()),
                fileService);
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject("sk4cks").build();

        service.checkPassword(jwt, new PasswordCheckRequest("old-pass"));

        verify(authServerClient).checkPassword("sk4cks", "old-pass");
    }

    @Test
    void saveSignatures_clearsActiveWhenListIsEmpty() {
        AccountService service = new AccountService(
                authServerClient,
                sysUserProfileRepository,
                sysMailSignatureRepository,
                new FileStore(dir.toString()),
                fileService);
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject("sk4cks").build();
        SysUserProfile user = new SysUserProfile(3L, 7L);
        SysMailSignature signature = SysMailSignature.create(3L, "기본", "<p>홍길동</p>", 3L);
        signature.assignActive(true, 3L);
        when(sysUserProfileRepository.findByUserIdAndDelYn("sk4cks", DelYn.N))
                .thenReturn(Optional.of(user));
        when(sysMailSignatureRepository.findByUserSeqAndDelYnOrderBySignatureSeqAsc(3L, DelYn.N))
                .thenReturn(List.of(signature));

        service.saveSignatures(jwt, List.of());

        assertThat(signature.getDelYn()).isEqualTo(DelYn.Y);
        assertThat(signature.isActive()).isFalse();
    }

    @Test
    void saveSignatures_rejectsTwoActive() {
        AccountService service = new AccountService(
                authServerClient,
                sysUserProfileRepository,
                sysMailSignatureRepository,
                new FileStore(dir.toString()),
                fileService);
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject("sk4cks").build();
        when(sysUserProfileRepository.findByUserIdAndDelYn("sk4cks", DelYn.N))
                .thenReturn(Optional.of(new SysUserProfile(3L, 7L)));

        assertThatThrownBy(() -> service.saveSignatures(jwt, List.of(
                new SignatureSaveRequest(null, "업무", "<p>하나</p>", true),
                new SignatureSaveRequest(null, "개인", "<p>둘</p>", true))))
                .isInstanceOf(ResponseStatusException.class);
    }
}
