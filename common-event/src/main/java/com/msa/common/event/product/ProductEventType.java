package com.msa.common.event.product;

public final class ProductEventType {

    public static final String CREATED = "ProductCreated";
    public static final String UPDATED = "ProductUpdated";
    public static final String DELETED = "ProductDeleted";
    public static final String SOLD_OUT = "ProductSoldOut";

    private ProductEventType() {
    }
}
