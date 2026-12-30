
package com.findit.dto;

import java.time.LocalDate;

public class LostItemResponse {

    private Long id;
    private String itemName;
    private String description;
    private String category;
    private String colour;
    private String brand;
    private String location;
    private LocalDate dateLost;

    // Cloudinary image details
    private String imageUrl;
    private String imagePublicId;

    // Original constructor
    public LostItemResponse(
            Long id,
            String itemName,
            String description,
            String category,
            String colour,
            String brand,
            String location,
            LocalDate dateLost) {

        this(
                id, itemName, description, category,
                colour, brand, location, dateLost,
                null, null
        );
    }

    // Constructor including image details
    public LostItemResponse(
            Long id,
            String itemName,
            String description,
            String category,
            String colour,
            String brand,
            String location,
            LocalDate dateLost,
            String imageUrl,
            String imagePublicId) {

        this.id = id;
        this.itemName = itemName;
        this.description = description;
        this.category = category;
        this.colour = colour;
        this.brand = brand;
        this.location = location;
        this.dateLost = dateLost;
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

    public LocalDate getDateLost() {
        return dateLost;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getImagePublicId() {
        return imagePublicId;
    }
}
