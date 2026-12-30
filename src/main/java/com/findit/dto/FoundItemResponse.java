
package com.findit.dto;

import java.time.LocalDate;

import com.findit.entity.ItemStatus;

public class FoundItemResponse {

    private Long id;
    private String itemName;
    private String description;
    private String category;
    private String colour;
    private String brand;
    private String location;
    private LocalDate dateFound;
    private ItemStatus status;

    // Cloudinary image details
    private String imageUrl;
    private String imagePublicId;

    public FoundItemResponse(
            Long id,
            String itemName,
            String description,
            String category,
            String colour,
            String brand,
            String location,
            LocalDate dateFound,
            ItemStatus status) {

        this(
                id, itemName, description, category, colour,
                brand, location, dateFound, status, null, null
        );
    }

    public FoundItemResponse(
            Long id,
            String itemName,
            String description,
            String category,
            String colour,
            String brand,
            String location,
            LocalDate dateFound,
            ItemStatus status,
            String imageUrl,
            String imagePublicId) {

        this.id = id;
        this.itemName = itemName;
        this.description = description;
        this.category = category;
        this.colour = colour;
        this.brand = brand;
        this.location = location;
        this.dateFound = dateFound;
        this.status = status;
        this.imageUrl = imageUrl;
        this.imagePublicId = imagePublicId;
    }

    public Long getId() {
        return id;
    }

    public String getItemName() {
        return itemName;
    }

    public String getDescription() {
        return description;
    }

    public String getCategory() {
        return category;
    }

    public String getColour() {
        return colour;
    }

    public String getBrand() {
        return brand;
    }

    public String getLocation() {
        return location;
    }

    public LocalDate getDateFound() {
        return dateFound;
    }

    public ItemStatus getStatus() {
        return status;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getImagePublicId() {
        return imagePublicId;
    }
}
