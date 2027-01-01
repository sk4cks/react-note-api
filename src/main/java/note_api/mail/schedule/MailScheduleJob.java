package note_api.mail.schedule;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import note_api.common.exception.ApiException;
import note_api.common.exception.ErrorCode;
import note_api.mail.MailService;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 발송 시각이 지난 예약을 30초마다 보내는 Job. 실패는 다시 보내지 않음. */
@Slf4j
@Component
@RequiredArgsConstructor
public class MailScheduleJob {

    private final MailScheduleService mailScheduleService;
    private final MailService mailService;

    /** 기동 직후 발송중에 멈춘 예약을 실패로 정리. */
    @EventListener(ApplicationReadyEvent.class)
    public void failStuckSending() {

        int count = mailScheduleService.failStuckSending();

        if (count > 0) {
            log.warn("Marked {} stuck mail schedules as failed", count);
        }
    }

    /** 이전 실행이 끝나고 30초 뒤 다시 도는 예약 발송. */
    @Scheduled(fixedDelay = 30_000, initialDelay = 30_000)
    public void sendDue() {

        for (Long scheduleSeq : mailScheduleService.dueScheduleSeqs()) {
            // 다른 실행·취소가 먼저 바꿨으면 건너뜀.
            if (!mailScheduleService.claimSending(scheduleSeq)) {
                continue;
            }

            // 상태 저장이 실패해도 다음 예약은 계속 발송.
            try {
                send(scheduleSeq);

            } catch (RuntimeException ex) {
                log.error("Mail schedule {} status update failed", scheduleSeq, ex);
            }
        }
    }

    /** 선점한 예약 한 건 발송. 실패하면 사유를 남기는 실패 처리. */
    private void send(Long scheduleSeq) {
        try {
            MailScheduleService.ScheduledSend scheduled = mailScheduleService.loadSend(scheduleSeq);
            mailService.sendMessage(scheduled.userId(), scheduled.request());

        } catch (RuntimeException ex) {
            log.warn("Mail schedule {} send failed", scheduleSeq, ex);
            mailScheduleService.markFailed(scheduleSeq, failReason(ex));
            return;
        }

        mailScheduleService.markSent(scheduleSeq);
    }

    /** 화면에 보일 실패 사유. 첨부·연동 오류는 그 안내, 그 외는 일반 문구. */
    private static String failReason(RuntimeException ex) {

        if (ex instanceof ApiException apiException) {
            ErrorCode code = apiException.getErrorCode();

            if (code == ErrorCode.MAIL_GOOGLE_NOT_LINKED) {
                return "MAIL_SCHEDULE_FAIL_GOOGLE";
            }

            if (code == ErrorCode.USER_NOT_FOUND) {
                return "MAIL_SCHEDULE_FAIL_ACCOUNT";
            }

            if (code == ErrorCode.MAIL_ATTACHMENT_TOO_MANY && apiException.getArgs().length > 0) {
                return "MAIL_SCHEDULE_FAIL_ATTACH_MANY:" + apiException.getArgs()[0];
            }

            if (code == ErrorCode.MAIL_ATTACHMENT_TOO_LARGE && apiException.getArgs().length > 0) {
                return "MAIL_SCHEDULE_FAIL_ATTACH_LARGE:" + apiException.getArgs()[0];
            }

            if (code.name().startsWith("MAIL_ATTACHMENT") || code == ErrorCode.MAIL_SCHEDULE_ATTACH_MISSING) {
                return "MAIL_SCHEDULE_FAIL_ATTACH";
            }
        }

        return "MAIL_SEND_FAILED";
    }
}

