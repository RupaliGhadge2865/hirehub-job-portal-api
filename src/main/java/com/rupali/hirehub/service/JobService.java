package com.rupali.hirehub.service;

import com.rupali.hirehub.dto.JobRequest;
import com.rupali.hirehub.dto.JobResponse;
import com.rupali.hirehub.dto.PageResponse;
import com.rupali.hirehub.entity.Job;
import com.rupali.hirehub.entity.JobStatus;
import com.rupali.hirehub.entity.JobType;
import com.rupali.hirehub.entity.User;
import com.rupali.hirehub.exception.BadRequestException;
import com.rupali.hirehub.exception.ResourceNotFoundException;
import com.rupali.hirehub.repository.JobRepository;
import com.rupali.hirehub.repository.UserRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobService {

    private final JobRepository jobRepository;
    private final UserRepository userRepository;

    public JobService(JobRepository jobRepository, UserRepository userRepository) {
        this.jobRepository = jobRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public JobResponse createJob(JobRequest request, String recruiterEmail) {
        validateSalaryRange(request);
        User recruiter = userRepository.findByEmail(recruiterEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Job job = new Job();
        copyFields(request, job);
        job.setStatus(JobStatus.OPEN);
        job.setPostedBy(recruiter);
        return JobResponse.from(jobRepository.save(job));
    }

    @Transactional
    public JobResponse updateJob(Long jobId, JobRequest request, String recruiterEmail) {
        validateSalaryRange(request);
        Job job = findOwnedJob(jobId, recruiterEmail);
        copyFields(request, job);
        return JobResponse.from(job); // managed entity: changes are flushed on commit
    }

    @Transactional
    public JobResponse closeJob(Long jobId, String recruiterEmail) {
        Job job = findOwnedJob(jobId, recruiterEmail);
        job.setStatus(JobStatus.CLOSED);
        return JobResponse.from(job);
    }

    @Transactional(readOnly = true)
    public JobResponse getJob(Long jobId) {
        return JobResponse.from(findJob(jobId));
    }

    @Transactional(readOnly = true)
    public PageResponse<JobResponse> searchOpenJobs(String keyword, String location, JobType jobType, Pageable pageable) {
        return PageResponse.from(
                jobRepository.search(JobStatus.OPEN, blankToNull(keyword), blankToNull(location), jobType, pageable)
                        .map(JobResponse::from));
    }

    @Transactional(readOnly = true)
    public PageResponse<JobResponse> getMyJobs(String recruiterEmail, Pageable pageable) {
        return PageResponse.from(jobRepository.findByPostedByEmail(recruiterEmail, pageable).map(JobResponse::from));
    }

    /** Loads a job and checks that the logged-in recruiter is the one who posted it. */
    Job findOwnedJob(Long jobId, String recruiterEmail) {
        Job job = findJob(jobId);
        if (!job.getPostedBy().getEmail().equals(recruiterEmail)) {
            throw new AccessDeniedException("You can only manage jobs that you posted");
        }
        return job;
    }

    Job findJob(Long jobId) {
        return jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found with id " + jobId));
    }

    private void copyFields(JobRequest request, Job job) {
        job.setTitle(request.title().trim());
        job.setDescription(request.description().trim());
        job.setCompany(request.company().trim());
        job.setLocation(request.location().trim());
        job.setMinSalary(request.minSalary());
        job.setMaxSalary(request.maxSalary());
        job.setJobType(request.jobType());
    }

    private void validateSalaryRange(JobRequest request) {
        if (request.minSalary() != null && request.maxSalary() != null && request.minSalary() > request.maxSalary()) {
            throw new BadRequestException("Minimum salary cannot be greater than maximum salary");
        }
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
