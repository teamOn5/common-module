package com.msa.common.event.live;

import java.util.UUID;

public record LiveProduct(
        UUID productUuid,
        UUID productOptionUuid
) {
}
