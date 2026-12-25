package note_api.user;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 로그인 계정 조회·프로필 사진·비밀번호 변경·서명. */
@RestController
@RequestMapping("/api/account")
public class AccountController {

    private final AccountService accountService;

    /** 계정 조회·저장 서비스 주입. */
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

    /** 현재 비밀번호 확인. 저장 확인 전에 호출. */
    @PostMapping("/password-check")
    public ResponseEntity<Void> checkPassword(
            @AuthenticationPrincipal Jwt jwt, @RequestBody PasswordCheckRequest request) {
        accountService.checkPassword(jwt, request);

        return ResponseEntity.noContent().build();
    }

    /** 서명 목록 조회. */
    @GetMapping("/signatures")
    public List<SignatureResponse> getSignatures(@AuthenticationPrincipal Jwt jwt) {
        return accountService.getSignatures(jwt);
    }

    /** 서명 목록 저장. */
    @PostMapping("/signatures")
    public ResponseEntity<Void> saveSignatures(
            @AuthenticationPrincipal Jwt jwt, @RequestBody List<SignatureSaveRequest> signatures) {
        accountService.saveSignatures(jwt, signatures);

        return ResponseEntity.noContent().build();
    }

    /** 프로필 사진 저장. image가 있으면 저장, removeImage면 삭제. */
    @PostMapping("/profile-image")
    public ResponseEntity<Void> saveProfile(
            @AuthenticationPrincipal Jwt jwt, @RequestBody ProfileImageSaveRequest request) {
        accountService.saveProfile(jwt, request);

        return ResponseEntity.noContent().build();
    }

    /** 비밀번호 변경. */
    @PostMapping("/password")
    public ResponseEntity<Void> savePassword(
            @AuthenticationPrincipal Jwt jwt, @RequestBody AccountPasswordSaveRequest request) {
        accountService.savePassword(jwt, request);

        return ResponseEntity.noContent().build();
    }
}
