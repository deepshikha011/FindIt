
package com.findit.service;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

@Service
public class ImageUploadService {

    private final Cloudinary cloudinary;

    public ImageUploadService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    public Map<String, String> uploadImage(MultipartFile image)
            throws IOException {

        Map<?, ?> uploadResult = cloudinary.uploader().upload(
                image.getBytes(),
                ObjectUtils.asMap("folder", "findit/items")
        );

        String imageUrl = uploadResult.get("secure_url").toString();

        String imagePublicId = uploadResult.get("public_id").toString();

        Map<String, String> imageDetails = new HashMap<>();

        imageDetails.put("imageUrl", imageUrl);
        imageDetails.put("imagePublicId", imagePublicId);

        return imageDetails;
    }
}
