package io.github.stickin.oms.customer.dto;

import io.github.stickin.oms.customer.model.CustomerStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record CustomerRequest(
        @NotBlank String firstName,
        @NotBlank String lastName,
        @NotBlank @Email String email,
        CustomerStatus status
) {
}
