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

import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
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
    private FileService fileService;

    @Test
    void saveAndRead_writeFileAndStorePath() {
        AccountService service = new AccountService(
                authServerClient, sysUserProfileRepository, new FileStore(dir.toString()), fileService);
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject("sk4cks").build();
        when(sysUserProfileRepository.findByUserIdAndDelYn("sk4cks", DelYn.N))
                .thenReturn(Optional.of(new SysUserProfile(3L, 7L)));
        when(fileService.findActive(7L)).thenReturn(
                Optional.of(new StoredFile(1L, 7L, "profile-image/sk4cks.jpg", "face.png", "image/jpeg", 3)));
        when(fileService.replaceActive(7L, "profile-image/sk4cks.jpg", "face.png", "image/jpeg", 3, 3L))
                .thenReturn("");

        service.save(jwt, new AccountSaveRequest("data:image/jpeg;base64,aaaa", "face.png", null, null, false));

        assertThat(dir.resolve("profile-image/sk4cks.jpg")).isRegularFile();
        assertThat(service.getProfileImage(jwt)).isEqualTo("data:image/jpeg;base64,aaaa");
        verify(fileService).replaceActive(7L, "profile-image/sk4cks.jpg", "face.png", "image/jpeg", 3, 3L);
    }
}
