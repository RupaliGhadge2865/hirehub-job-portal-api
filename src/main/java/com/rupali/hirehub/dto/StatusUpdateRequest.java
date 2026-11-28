package com.rupali.hirehub.dto;

import com.rupali.hirehub.entity.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

public record StatusUpdateRequest(
        @NotNull(message = "Status is required") ApplicationStatus status
) {
}
