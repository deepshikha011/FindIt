package com.findit.repository;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

import org.springframework.data.jpa.repository.JpaRepository;

import com.findit.entity.FoundItem;
import com.findit.entity.ItemStatus;

public interface FoundItemRepository
        extends JpaRepository<FoundItem, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<FoundItem> findLockedById(Long id);

    List<FoundItem> findByUser_Id(Long userId);

    // Retrieve found items with a particular status
    List<FoundItem> findByStatus(ItemStatus status);
}
