package com.rupali.hirehub.dto;

import com.rupali.hirehub.entity.ApplicationStatus;
import com.rupali.hirehub.entity.JobApplication;

import java.time.LocalDateTime;

public record ApplicationResponse(
        Long id,
        Long jobId,
        String jobTitle,
        String company,
        String candidateName,
        String candidateEmail,
        String coverLetter,
        ApplicationStatus status,
        LocalDateTime appliedAt
) {
    public static ApplicationResponse from(JobApplication application) {
        return new ApplicationResponse(
                application.getId(),
                application.getJob().getId(),
                application.getJob().getTitle(),
                application.getJob().getCompany(),
                application.getCandidate().getName(),
                application.getCandidate().getEmail(),
                application.getCoverLetter(),
                application.getStatus(),
                application.getAppliedAt());
    }
}
