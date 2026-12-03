package com.erikferreira.stocksync.service.validation;

import com.erikferreira.stocksync.service.exceptions.InvalidSortException;
import org.springframework.data.domain.Pageable;

import java.util.Set;

public final class PageableSortValidator {

    private PageableSortValidator() {}

    public enum Resource {
        PRODUCT("id", "sku", "name", "description", "basePrice", "active"),
        SALES_CHANNEL("id", "name", "type", "baseUrl", "active"),
        ORDER("id", "externalOrderId", "orderDate", "status", "stockDeducted"),
        MARKETPLACE_LISTING("id", "listingId", "listingUrl", "status", "lastSyncedAt"),
        STOCK_MOVEMENT("id", "occurredAt", "quantity", "type", "originType", "originId", "note"),
        SYNC_EVENT("id", "externalOrderId", "timestamp", "status", "attempts"),
        USER("id", "username", "role", "active", "createdAt");

        private final Set<String> allowedProperties;

        Resource(String... properties) {
            this.allowedProperties = Set.of(properties);
        }
    }

    public static void validate(Pageable pageable, Resource resource) {
        for (var order : pageable.getSort()) {
            if (!resource.allowedProperties.contains(order.getProperty())) {
                throw new InvalidSortException();
            }
        }
    }
}