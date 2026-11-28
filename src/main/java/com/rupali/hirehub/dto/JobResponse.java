package com.rupali.hirehub.dto;

import com.rupali.hirehub.entity.Job;
import com.rupali.hirehub.entity.JobStatus;
import com.rupali.hirehub.entity.JobType;

import java.time.LocalDateTime;

public record JobResponse(
        Long id,
        String title,
        String description,
        String company,
        String location,
        Integer minSalary,
        Integer maxSalary,
        JobType jobType,
        JobStatus status,
        String postedBy,
        LocalDateTime createdAt
) {
    public static JobResponse from(Job job) {
        return new JobResponse(
                job.getId(),
                job.getTitle(),
                job.getDescription(),
                job.getCompany(),
                job.getLocation(),
                job.getMinSalary(),
                job.getMaxSalary(),
                job.getJobType(),
                job.getStatus(),
                job.getPostedBy().getName(),
                job.getCreatedAt());
    }
}
