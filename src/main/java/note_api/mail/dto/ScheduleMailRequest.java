package note_api.mail.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;

/** 보내기 예약. 메일 내용은 발송과 같은 검사, 발송 시각은 시간대가 붙은 값. */
public record ScheduleMailRequest(
        @NotNull(message = "MAIL_REQUIRED") @Valid SendMailRequest mail,
        @NotNull(message = "SEND_AT_REQUIRED") OffsetDateTime sendAt) {}
