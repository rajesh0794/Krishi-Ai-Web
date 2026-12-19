package com.krishiai.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class TomcatMultipartReproTest {

    @Autowired
    private TestRestTemplate restTemplate;

    private HttpEntity<MultiValueMap<String, Object>> imageMultipart(String fieldName, String filename) throws Exception {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB);
        var g = img.createGraphics();
        g.setColor(Color.GREEN);
        g.fillRect(0, 0, 16, 16);
        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);

        ByteArrayResource resource = new ByteArrayResource(baos.toByteArray()) {
            @Override
            public String getFilename() {
                return filename;
            }
        };

        HttpHeaders partHeaders = new HttpHeaders();
        partHeaders.setContentType(MediaType.IMAGE_PNG);
        HttpEntity<ByteArrayResource> filePart = new HttpEntity<>(resource, partHeaders);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add(fieldName, filePart);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        return new HttpEntity<>(body, headers);
    }

    @Test
    @DisplayName("Embedded Tomcat accepts multipart uploads for soil and crop identification endpoints")
    void multipartWorksOnEmbeddedTomcat() throws Exception {
        ResponseEntity<String> soilRes = restTemplate.postForEntity(
                "/api/soil-image-analysis", imageMultipart("image", "soil.png"), String.class);
        assertThat(soilRes.getStatusCode().value()).isEqualTo(200);
        assertThat(soilRes.getBody()).contains("soil_type");

        // Without external vision API keys in test profile, should return 503 (never 500 multipart failure)
        ResponseEntity<String> cropRes = restTemplate.postForEntity(
                "/api/cropidentification/identify", imageMultipart("image", "crop.png"), String.class);
        assertThat(cropRes.getStatusCode().value()).isEqualTo(503);
        assertThat(cropRes.getBody()).contains("SERVICE_UNAVAILABLE");
    }
}
