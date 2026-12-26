package note_api.mail;

import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;

/** 목록 미리보기 글의 공백 정리와 HTML 엔티티 해제. */
public final class MailPreviewText {

    private MailPreviewText() {
    }

    /** nbsp를 공백으로 바꾸고 공백을 줄이는 일반 글 미리보기 정리. */
    public static String compact(String text) {
        if (!StringUtils.hasText(text)) {
            return "";
        }

        return text.replace('\u00a0', ' ').replaceAll("\\s+", " ").trim();
    }

    /** HTML 엔티티를 푼 뒤 공백을 줄이는 HTML·Gmail snippet 미리보기 정리. */
    public static String compactHtml(String html) {
        if (!StringUtils.hasText(html)) {
            return "";
        }

        return compact(HtmlUtils.htmlUnescape(html));
    }
}
