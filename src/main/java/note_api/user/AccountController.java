package note_api.user;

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

    /** 입력된 사진과 비밀번호 저장. */
    @PostMapping
    public ResponseEntity<Void> save(
            @AuthenticationPrincipal Jwt jwt, @RequestBody AccountSaveRequest request) {
        accountService.save(jwt, request);

        return ResponseEntity.noContent().build();
    }
}
