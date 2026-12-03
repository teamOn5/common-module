package com.msa.common.event.shop;

public final class ShopEventType {

    public static final String CREATED = "ShopCreated";
    public static final String UPDATED = "ShopUpdated";
    public static final String STATUS_CHANGED = "ShopStatusChanged";
    public static final String SUBSCRIBED = "ShopSubscribed";
    public static final String UNSUBSCRIBED = "ShopUnsubscribed";
    public static final String STAFF_INVITED = "ShopStaffInvited";

    private ShopEventType() {
    }
}
