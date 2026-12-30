
package com.findit.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.findit.entity.Claim;
import com.findit.enums.ClaimStatus;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

    boolean existsByMatch_LostItem_IdAndStatus(Long lostId, ClaimStatus status);

    boolean existsByMatch_FoundItem_IdAndStatus(Long foundId, ClaimStatus status);

    @Query("select c.match.id from Claim c where c.id = :id")
    Optional<Long> findMatchIdById(@Param("id") Long id);

    List<Claim> findByMatch_IdInAndStatus(Collection<Long> ids, ClaimStatus status);

    // Find claims submitted by a particular user
    List<Claim> findByClaimant_IdOrderByCreatedAtDesc(Long claimantId);

    // Find claims received by a particular finder
    List<Claim> findByMatch_FoundItem_User_IdOrderByCreatedAtDesc(
            Long finderId
    );

    // Check whether an active claim already exists for a match
    boolean existsByMatch_IdAndStatusIn(
            Long matchId,
            Collection<ClaimStatus> statuses
    );
}
