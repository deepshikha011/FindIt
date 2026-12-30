package com.findit.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.findit.entity.Match;

public interface MatchRepository extends JpaRepository<Match, Long> {

    interface ItemIds {
        Long getLostId();
        Long getFoundId();
    }

    @Query("select m.lostItem.id as lostId, m.foundItem.id as foundId from Match m where m.id = :id")
    Optional<ItemIds> findItemIds(@Param("id") Long id);

    List<Match> findByLostItem_IdOrFoundItem_Id(Long lostId, Long foundId);

    @Query("select count(c) from Claim c where c.match.id in :ids")
    long countLinkedClaims(@Param("ids") List<Long> ids);

    // Called within the report owner's deletion transaction.
    default boolean removeIfUnclaimed(List<Match> linked) {
        if (linked.isEmpty()) return true;
        List<Long> ids = linked.stream().map(Match::getId).toList();
        if (countLinkedClaims(ids) > 0) return false;
        deleteAll(linked);
        flush();
        return true;
    }

    Optional<Match> findByLostItem_IdAndFoundItem_Id(
            Long lostItemId,
            Long foundItemId
    );

    List<Match> findByLostItem_Id(Long lostItemId);

    List<Match> findByFoundItem_Id(Long foundItemId);

    List<Match> findByLostItem_User_Id(Long userId);

    List<Match> findByFoundItem_User_Id(Long userId);
}