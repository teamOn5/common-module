package com.msa.common.event.order;

public record OrderItemLine(
        String orderItemUuid,
        String shopUuid,
        String productUuid,
        String optionCombinationUuid,
        int quantity,
        long saleUnitPrice,
        long lineAmount,
        long couponDiscountAmount,
        String purchaseChannel,
        String sourceContentUuid,
        String cartItemUuid
) {
}
