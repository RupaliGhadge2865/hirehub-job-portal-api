package com.rupali.hirehub.service;

import com.rupali.hirehub.dto.ApplicationResponse;
import com.rupali.hirehub.dto.ApplyRequest;
import com.rupali.hirehub.dto.PageResponse;
import com.rupali.hirehub.entity.Job;
import com.rupali.hirehub.entity.JobApplication;
import com.rupali.hirehub.entity.JobStatus;
import com.rupali.hirehub.entity.User;
import com.rupali.hirehub.entity.ApplicationStatus;
import com.rupali.hirehub.exception.BadRequestException;
import com.rupali.hirehub.exception.DuplicateResourceException;
import com.rupali.hirehub.exception.ResourceNotFoundException;
import com.rupali.hirehub.repository.JobApplicationRepository;
import com.rupali.hirehub.repository.UserRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApplicationService {

    private final JobApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final JobService jobService;

    public ApplicationService(JobApplicationRepository applicationRepository, UserRepository userRepository,
                              JobService jobService) {
        this.applicationRepository = applicationRepository;
        this.userRepository = userRepository;
        this.jobService = jobService;
    }

    @Transactional
    public ApplicationResponse apply(Long jobId, ApplyRequest request, String candidateEmail) {
        Job job = jobService.findJob(jobId);
        if (job.getStatus() != JobStatus.OPEN) {
            throw new BadRequestException("This job is closed and no longer accepts applications");
        }
        User candidate = userRepository.findByEmail(candidateEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (applicationRepository.existsByJobIdAndCandidateId(jobId, candidate.getId())) {
            throw new DuplicateResourceException("You have already applied to this job");
        }

        JobApplication application = new JobApplication();
        application.setJob(job);
        application.setCandidate(candidate);
        application.setCoverLetter(request == null ? null : request.coverLetter());
        application.setStatus(ApplicationStatus.APPLIED);
        return ApplicationResponse.from(applicationRepository.save(application));
    }

    @Transactional(readOnly = true)
    public PageResponse<ApplicationResponse> getMyApplications(String candidateEmail, Pageable pageable) {
        return PageResponse.from(
                applicationRepository.findByCandidateEmail(candidateEmail, pageable).map(ApplicationResponse::from));
    }

    /** Only the recruiter who posted the job can see who applied. */
    @Transactional(readOnly = true)
    public PageResponse<ApplicationResponse> getApplicationsForJob(Long jobId, String recruiterEmail, Pageable pageable) {
        jobService.findOwnedJob(jobId, recruiterEmail);
        return PageResponse.from(applicationRepository.findByJobId(jobId, pageable).map(ApplicationResponse::from));
    }

    @Transactional
    public ApplicationResponse updateStatus(Long applicationId, ApplicationStatus newStatus, String recruiterEmail) {
        JobApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id " + applicationId));
        if (!application.getJob().getPostedBy().getEmail().equals(recruiterEmail)) {
            throw new AccessDeniedException("You can only review applications for jobs that you posted");
        }
        if (newStatus == ApplicationStatus.APPLIED) {
            throw new BadRequestException("Status can only be changed to SHORTLISTED, REJECTED or HIRED");
        }
        application.setStatus(newStatus);
        return ApplicationResponse.from(application);
    }
}
