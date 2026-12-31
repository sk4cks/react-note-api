package note_api.mail.schedule;

import java.util.List;

/** MAIL_SCHEDULE.STATUS 값. */
public final class MailScheduleStatus {

    public static final String WAIT = "WAIT";
    public static final String SENDING = "SENDING";
    public static final String SENT = "SENT";
    public static final String FAILED = "FAILED";
    public static final String CANCELED = "CANCELED";

    /** 예약편지함에 보이는 상태. */
    public static final List<String> VISIBLE = List.of(WAIT, SENDING, FAILED);

    /** 사용자가 취소·삭제할 수 있는 상태. */
    public static final List<String> CANCELABLE = List.of(WAIT, FAILED);

    private MailScheduleStatus() {
    }
}
