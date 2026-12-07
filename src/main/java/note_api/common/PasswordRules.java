package note_api.common;

import java.util.regex.Pattern;

/** 가입·변경 비밀번호. 8자 이상 100자 이하, 영문·숫자·특수문자 포함. */
public final class PasswordRules {

    public static final String MESSAGE =
            "비밀번호는 8자 이상 100자 이하이며 영문, 숫자, 특수문자를 포함해야 합니다.";

    public static final String PATTERN =
            "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z\\d\\s]).{8,100}$";

    private static final Pattern RULE = Pattern.compile(PATTERN);

    private PasswordRules() {
    }

    /** 규칙을 만족하면 true. */
    public static boolean matches(String password) {
        return password != null && RULE.matcher(password).matches();
    }
}
