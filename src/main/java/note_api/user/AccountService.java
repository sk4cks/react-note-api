package note_api.user;

import note_api.auth.AuthServerClient;
import note_api.auth.dto.UserResponse;
import note_api.common.exception.AuthServerException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.function.Supplier;

/** 로그인 계정의 조회·비밀번호 변경. Auth 내부 API만 호출. */
@Service
public class AccountService {

    private final AuthServerClient authServerClient;

    /** Auth Server 호출 클라이언트 주입. */
    public AccountService(AuthServerClient authServerClient) {
        this.authServerClient = authServerClient;
    }

    /** JWT sub로 아이디·메일 주소·로그인 방식 조회. */
    public AccountResponse getAccount(Jwt jwt) {

        UserResponse user = call(() -> authServerClient.getUser(userId(jwt)));

        return new AccountResponse(user.userId(), user.mailAddress(), user.authProvider());
    }

    /** 로컬 계정 비밀번호 변경. SNS는 Auth가 거절. */
    public void changePassword(Jwt jwt, PasswordChangeRequest request) {
        call(() -> {
            authServerClient.changePassword(userId(jwt), request.currentPassword(), request.newPassword());

            return Boolean.TRUE;
        });
    }

    /** JWT subject. 없으면 400. */
    private static String userId(Jwt jwt) {

        String userId = jwt.getSubject();

        if (!StringUtils.hasText(userId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "user id missing");
        }

        return userId;
    }

    /** Auth 4xx body를 프론트가 그대로 쓰게 전달. */
    private <T> T call(Supplier<T> action) {
        try {
            return action.get();

        } catch (HttpStatusCodeException ex) {
            throw new AuthServerException(ex.getStatusCode(), ex.getResponseBodyAsString());
        }
    }
}
