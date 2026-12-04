package note_api.user;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 로그인 계정 조회·프로필 사진·비밀번호 변경. */
@RestController
@RequestMapping("/api/account")
public class AccountController {

    private final AccountService accountService;

    /** 계정 조회·비밀번호 변경 서비스 주입. */
    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    /** 아이디·메일 주소·로그인 방식 조회. */
    @GetMapping
    public AccountResponse getAccount(@AuthenticationPrincipal Jwt jwt) {
        return accountService.getAccount(jwt);
    }

    /** 프로필 사진 조회. */
    @GetMapping("/profile-image")
    public ProfileImageResponse getProfileImage(@AuthenticationPrincipal Jwt jwt) {
        return new ProfileImageResponse(accountService.getProfileImage(jwt));
    }

    /** 프로필 사진 저장. */
    @PostMapping("/profile-image")
    public ResponseEntity<Void> saveProfileImage(
            @AuthenticationPrincipal Jwt jwt, @RequestBody ProfileImageResponse request) {
        accountService.saveProfileImage(jwt, request == null ? "" : request.image());

        return ResponseEntity.noContent().build();
    }

    /** 로컬 비밀번호 변경. */
    @PostMapping("/password")
    public ResponseEntity<Void> changePassword(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PasswordChangeRequest request) {
        accountService.changePassword(jwt, request);

        return ResponseEntity.noContent().build();
    }
}
