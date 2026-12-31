package note_api.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** app.mail.schedule-enabled가 true일 때만 켜는 예약 발송 스케줄링. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "app.mail.schedule-enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {
}
