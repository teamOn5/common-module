package com.msa.common.event.live;

import java.util.UUID;

public record LiveHost(
        String nickname,
        int displayOrder,
        UUID profileMediaUuid,
        String profileImageUrl
) {
}
