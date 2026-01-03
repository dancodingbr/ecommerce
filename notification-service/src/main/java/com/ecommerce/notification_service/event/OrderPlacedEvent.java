package com.ecommerce.notification_service.event;

public record OrderPlacedEvent(String orderReference, String email) {
}
