package note_api.user;

/** 현재 비밀번호 확인 요청. */
public record PasswordCheckRequest(String currentPassword) {}
