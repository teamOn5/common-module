package com.msa.common.event.shop;

import java.time.LocalDateTime;
import java.util.UUID;

public record ShopStaffInvitedEvent(
        UUID shopUuid,
        String shopName,
        UUID invitedUserUuid,
        UUID inviterUuid,
        LocalDateTime invitedAt
) implements ShopEvent {

    @Override
    public String eventType() {
        return ShopEventType.STAFF_INVITED;
    }
}
