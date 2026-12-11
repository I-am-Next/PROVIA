package com.pm.bookingservice.integration.dto;

import java.util.List;
import java.util.UUID;

public record CustomerSummaryBatchRequest(
        List<UUID> userIds
) {
}