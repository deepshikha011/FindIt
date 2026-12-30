
package com.findit.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.findit.dto.ApiResponse;
import com.findit.dto.FoundItemRequest;
import com.findit.dto.FoundItemResponse;
import com.findit.dto.LostItemRequest;
import com.findit.dto.LostItemResponse;
import com.findit.service.FoundItemService;
import com.findit.service.LostItemService;

import jakarta.validation.Valid;

@RestController
public class HelloController {

    private final FoundItemService foundItemService;
    private final LostItemService lostItemService;

    public HelloController(
            FoundItemService foundItemService,
            LostItemService lostItemService) {

        this.foundItemService = foundItemService;
        this.lostItemService = lostItemService;
    }

    // 1. Test API
    @GetMapping("/api/hello")
    public String sayHello() {
        return "Hello! FindIt backend is running.";
    }

    // 2. Project Status API
    @GetMapping("/api/status")
    public Map<String, String> getStatus() {
        return Map.of(
                "project", "FindIt",
                "status", "Running",
                "message", "Backend is working successfully"
        );
    }

    // ==============================
    // FOUND ITEM APIs
    // ==============================

    // 3. Create a found item
    @PostMapping("/api/items/found")
    public ResponseEntity<ApiResponse<FoundItemResponse>> reportFoundItem(
            @Valid @RequestBody FoundItemRequest request) {

        FoundItemResponse response =
                foundItemService.createFoundItem(request);

        ApiResponse<FoundItemResponse> apiResponse =
                new ApiResponse<>(
                        true,
                        "Found item created successfully",
                        response
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(apiResponse);
    }

    // 4. Get all found items
    @GetMapping("/api/items/found")
    public ApiResponse<List<FoundItemResponse>> getAllFoundItems() {

        List<FoundItemResponse> items =
                foundItemService.getAllFoundItems();

        return new ApiResponse<>(
                true,
                "Found items retrieved successfully",
                items
        );
    }

    // 5. Get my found items
    @GetMapping("/api/items/found/my-items")
    public ApiResponse<List<FoundItemResponse>> getMyFoundItems() {

        List<FoundItemResponse> items =
                foundItemService.getMyFoundItems();

        return new ApiResponse<>(
                true,
                "Your found items retrieved successfully",
                items
        );
    }

    // 6. Update a found item
    @PutMapping("/api/items/found/{id}")
    public ApiResponse<FoundItemResponse> updateFoundItem(
            @PathVariable Long id,
            @Valid @RequestBody FoundItemRequest request) {

        FoundItemResponse response =
                foundItemService.updateFoundItem(id, request);

        return new ApiResponse<>(
                true,
                "Found item updated successfully",
                response
        );
    }

    // 7. Delete a found item
    @DeleteMapping("/api/items/found/{id}")
    public ResponseEntity<Void> deleteFoundItem(@PathVariable Long id) {

        foundItemService.deleteFoundItem(id);

        return ResponseEntity.noContent().build();
    }

    // ==============================
    // LOST ITEM APIs
    // ==============================

    // 8. Create a lost item
    @PostMapping("/api/items/lost")
    public ResponseEntity<ApiResponse<LostItemResponse>> reportLostItem(
            @Valid @RequestBody LostItemRequest request) {

        LostItemResponse response =
                lostItemService.createLostItem(request);

        ApiResponse<LostItemResponse> apiResponse =
                new ApiResponse<>(
                        true,
                        "Lost item created successfully",
                        response
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(apiResponse);
    }

    // 9. Get all lost items
    @GetMapping("/api/items/lost")
    public ApiResponse<List<LostItemResponse>> getAllLostItems() {

        List<LostItemResponse> items =
                lostItemService.getAllLostItems();

        return new ApiResponse<>(
                true,
                "Lost items retrieved successfully",
                items
        );
    }

    // 10. Get my lost items
    @GetMapping("/api/items/lost/my-items")
    public ApiResponse<List<LostItemResponse>> getMyLostItems() {

        List<LostItemResponse> items =
                lostItemService.getMyLostItems();

        return new ApiResponse<>(
                true,
                "Your lost items retrieved successfully",
                items
        );
    }

    // 11. Search lost items by name
    @GetMapping("/api/items/lost/search")
    public ApiResponse<List<LostItemResponse>> searchLostItems(
            @RequestParam String itemName) {

        List<LostItemResponse> items =
                lostItemService.searchLostItems(itemName);

        return new ApiResponse<>(
                true,
                "Lost items search completed successfully",
                items
        );
    }

    // 12. Search lost items by category
    @GetMapping("/api/items/lost/search/category")
    public ApiResponse<List<LostItemResponse>> searchLostItemsByCategory(
            @RequestParam String category) {

        List<LostItemResponse> items =
                lostItemService.searchLostItemsByCategory(category);

        return new ApiResponse<>(
                true,
                "Lost items category search completed successfully",
                items
        );
    }

    // 13. Search lost items by colour
    @GetMapping("/api/items/lost/search/colour")
    public ApiResponse<List<LostItemResponse>> searchLostItemsByColour(
            @RequestParam String colour) {

        List<LostItemResponse> items =
                lostItemService.searchLostItemsByColour(colour);

        return new ApiResponse<>(
                true,
                "Lost items colour search completed successfully",
                items
        );
    }

    // 14. Search lost items by location
    @GetMapping("/api/items/lost/search/location")
    public ApiResponse<List<LostItemResponse>> searchLostItemsByLocation(
            @RequestParam String location) {

        List<LostItemResponse> items =
                lostItemService.searchLostItemsByLocation(location);

        return new ApiResponse<>(
                true,
                "Lost items location search completed successfully",
                items
        );
    }

    // 15. Combined search using optional filters
    @GetMapping("/api/items/lost/search/filters")
    public ApiResponse<List<LostItemResponse>> searchLostItemsByFilters(
            @RequestParam(required = false) String itemName,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String colour,
            @RequestParam(required = false) String location) {

        List<LostItemResponse> items =
                lostItemService.searchLostItemsByFilters(
                        itemName,
                        category,
                        colour,
                        location
                );

        return new ApiResponse<>(
                true,
                "Lost items filtered search completed successfully",
                items
        );
    }

    // 16. Update a lost item
    @PutMapping("/api/items/lost/{id}")
    public ApiResponse<LostItemResponse> updateLostItem(
            @PathVariable Long id,
            @Valid @RequestBody LostItemRequest request) {

        LostItemResponse response =
                lostItemService.updateLostItem(id, request);

        return new ApiResponse<>(
                true,
                "Lost item updated successfully",
                response
        );
    }

    // 17. Delete a lost item
    @DeleteMapping("/api/items/lost/{id}")
    public ResponseEntity<Void> deleteLostItem(@PathVariable Long id) {

        lostItemService.deleteLostItem(id);

        return ResponseEntity.noContent().build();
    }
}
