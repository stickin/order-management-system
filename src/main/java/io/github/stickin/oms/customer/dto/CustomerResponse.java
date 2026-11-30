package io.github.stickin.oms.customer.dto;

import io.github.stickin.oms.customer.model.CustomerStatus;

import java.util.UUID;

public record CustomerResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        CustomerStatus status
) {
}
