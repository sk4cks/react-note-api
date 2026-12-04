package note_api.user;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.nio.file.Path;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpStatus.NO_CONTENT;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class ProfileImageStoreTest {

    @TempDir
    Path dir;

    @Test
    void saveAndRead_useLocalProfileImageDirectory() {
        ProfileImageStore store = new ProfileImageStore(dir.toString(), "", new RestTemplate());

        store.save("sk4cks", "data:image/jpeg;base64,aaaa");

        assertThat(dir.resolve("profile-image/sk4cks.jpg")).isRegularFile();
        assertThat(store.readDataUrl("sk4cks")).isEqualTo("data:image/jpeg;base64,aaaa");
    }

    @Test
    void saveAndRead_callFileServerProfileImage() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
        ProfileImageStore store = new ProfileImageStore("http://file-server", "test-key", restTemplate);
        byte[] bytes = Base64.getDecoder().decode("aaaa");

        server.expect(requestTo("http://file-server/files/profile-image/sk4cks.jpg"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(header("X-Internal-Api-Key", "test-key"))
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(bytes))
                .andRespond(withStatus(NO_CONTENT));
        server.expect(requestTo("http://file-server/files/profile-image/sk4cks.png"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withStatus(NO_CONTENT));
        server.expect(requestTo("http://file-server/files/profile-image/sk4cks.webp"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withStatus(NO_CONTENT));
        server.expect(requestTo("http://file-server/files/profile-image/sk4cks.jpg"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(OK).contentType(MediaType.IMAGE_JPEG).body(bytes));

        store.save("sk4cks", "data:image/jpeg;base64,aaaa");
        assertThat(store.readDataUrl("sk4cks")).isEqualTo("data:image/jpeg;base64,aaaa");
        server.verify();
    }
}
