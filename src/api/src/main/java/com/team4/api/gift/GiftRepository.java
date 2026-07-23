package com.team4.api.gift;

import com.team4.api.model.Gift;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface GiftRepository extends JpaRepository<Gift, UUID> {

    List<Gift> findBySenderIdOrderBySentAtDesc(UUID senderId);

    List<Gift> findByReceiverIdOrderBySentAtDesc(UUID receiverId);

    /** Sterge toate cadourile in care jucatorul e expeditor sau destinatar (cleanup la stergerea contului). */
    void deleteBySenderIdOrReceiverId(UUID senderId, UUID receiverId);
}
