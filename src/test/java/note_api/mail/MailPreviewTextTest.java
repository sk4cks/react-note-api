package note_api.mail;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MailPreviewTextTest {

    @Test
    void compact_keepsEntitiesAndCollapsesWhitespace() {
        assertThat(MailPreviewText.compact("A&amp;B\n오늘\u00a0하루도")).isEqualTo("A&amp;B 오늘 하루도");
        assertThat(MailPreviewText.compact("  ")).isEmpty();
        assertThat(MailPreviewText.compact(null)).isEmpty();
    }

    @Test
    void compactHtml_unescapesEntitiesAndNbsp() {
        assertThat(MailPreviewText.compactHtml("안녕하세요.&nbsp;오늘\n하루도")).isEqualTo("안녕하세요. 오늘 하루도");
        assertThat(MailPreviewText.compactHtml("A&amp;B")).isEqualTo("A&B");
        assertThat(MailPreviewText.compactHtml(null)).isEmpty();
    }
}
