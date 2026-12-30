package com.findit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import com.findit.controller.ImageUploadController;
import com.findit.service.ImageUploadService;
import com.cloudinary.Cloudinary;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

// Opt-in only. Creates one real Cloudinary image and leaves it in the account.
@EnabledIfEnvironmentVariable(named = "FINDIT_UPLOAD_TEST", matches = "enabled")
class CloudinaryUploadIT {
    @Test void uploadSyntheticImage() throws Exception {
        var cloud = new Cloudinary(java.util.Map.of(
                "cloud_name", System.getenv("CLOUDINARY_CLOUD_NAME"),
                "api_key", System.getenv("CLOUDINARY_API_KEY"),
                "api_secret", System.getenv("CLOUDINARY_API_SECRET")));
        var mvc = MockMvcBuilders.standaloneSetup(
                new ImageUploadController(new ImageUploadService(cloud))).build();
        var image = new BufferedImage(96, 96, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < 96; x++) {
            for (int y = 0; y < 96; y++) {
                image.setRGB(x, y, x + y < 96 ? 0x4842ce : 0xb5ceff);
            }
        }
        var buffer = new ByteArrayOutputStream();
        ImageIO.write(image, "png", buffer);
        var file = new MockMultipartFile("image", "findit-check.png", "image/png", buffer.toByteArray());
        try {
            var result = mvc.perform(multipart("/api/images/upload").file(file)).andReturn().getResponse();
            assertEquals(200, result.getStatus());
            var response = new ObjectMapper().readTree(result.getContentAsByteArray());
            assertTrue(response.path("imageUrl").asText().startsWith("https://"));
            assertFalse(response.path("imagePublicId").asText().isBlank());
            System.out.println("Uploaded test asset " + response.get("imagePublicId").asText());
        } catch (Exception ex) {
            Throwable cause = ex;
            while (cause.getCause() != null) cause = cause.getCause();
            fail("Upload failed: " + cause.getClass().getSimpleName());
        }
    }
}

