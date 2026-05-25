package com.erp.inventory.event;

import org.springframework.context.ApplicationEvent;

public class ReplenishmentEvent extends ApplicationEvent {
    private final Long replenishmentRequestId;

    public ReplenishmentEvent(Object source, Long replenishmentRequestId) {
        super(source);
        this.replenishmentRequestId = replenishmentRequestId;
    }

    public Long getReplenishmentRequestId() {
        return replenishmentRequestId;
    }
}
