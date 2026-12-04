package note_api.user;

/** 내 계정 조회 응답. 아이디·메일 주소·로그인 방식. */
public record AccountResponse(
        String userId,
        String mailAddress,
        String authProvider
) {}
