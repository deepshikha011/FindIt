
package com.findit.repository;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.findit.entity.LostItem;

public interface LostItemRepository extends JpaRepository<LostItem, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<LostItem> findLockedById(Long id);

    List<LostItem> findByItemNameContainingIgnoreCase(String itemName);

    List<LostItem> findByCategoryContainingIgnoreCase(String category);

    List<LostItem> findByColourContainingIgnoreCase(String colour);

    List<LostItem> findByLocationContainingIgnoreCase(String location);

    // Find all lost items reported by a particular user
    List<LostItem> findByUser_Id(Long userId);

    @Query("""
            SELECT item FROM LostItem item
            WHERE (:itemName = '' OR LOWER(item.itemName) LIKE LOWER(CONCAT('%', :itemName, '%')))
            AND (:category = '' OR LOWER(item.category) LIKE LOWER(CONCAT('%', :category, '%')))
            AND (:colour = '' OR LOWER(item.colour) LIKE LOWER(CONCAT('%', :colour, '%')))
            AND (:location = '' OR LOWER(item.location) LIKE LOWER(CONCAT('%', :location, '%')))
            """)
    List<LostItem> searchLostItems(
            @Param("itemName") String itemName,
            @Param("category") String category,
            @Param("colour") String colour,
            @Param("location") String location
    );
}
