package com.rupali.hirehub.dto;

import com.rupali.hirehub.entity.JobType;
import jakarta.validation.constraints.*;

public record JobRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 150, message = "Title must be at most 150 characters")
        String title,

        @NotBlank(message = "Description is required")
        @Size(max = 4000, message = "Description must be at most 4000 characters")
        String description,

        @NotBlank(message = "Company is required")
        @Size(max = 150)
        String company,

        @NotBlank(message = "Location is required")
        @Size(max = 100)
        String location,

        @PositiveOrZero(message = "Minimum salary cannot be negative")
        Integer minSalary,

        @PositiveOrZero(message = "Maximum salary cannot be negative")
        Integer maxSalary,

        @NotNull(message = "Job type is required")
        JobType jobType
) {
}
