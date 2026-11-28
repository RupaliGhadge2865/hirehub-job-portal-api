package com.rupali.hirehub.controller;

import com.rupali.hirehub.dto.JobRequest;
import com.rupali.hirehub.dto.JobResponse;
import com.rupali.hirehub.dto.PageResponse;
import com.rupali.hirehub.entity.JobType;
import com.rupali.hirehub.service.JobService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Jobs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @GetMapping("/api/jobs")
    @Operation(summary = "Search open jobs (public). Filters are optional; supports page, size and sort.")
    public PageResponse<JobResponse> searchJobs(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) JobType jobType,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return jobService.searchOpenJobs(keyword, location, jobType, pageable);
    }

    @GetMapping("/api/jobs/{id}")
    @Operation(summary = "Get one job by id (public)")
    public JobResponse getJob(@PathVariable Long id) {
        return jobService.getJob(id);
    }

    @PostMapping("/api/jobs")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('RECRUITER')")
    @Operation(summary = "Post a new job (RECRUITER)")
    public JobResponse createJob(@Valid @RequestBody JobRequest request,
                                 @AuthenticationPrincipal UserDetails user) {
        return jobService.createJob(request, user.getUsername());
    }

    @PutMapping("/api/jobs/{id}")
    @PreAuthorize("hasRole('RECRUITER')")
    @Operation(summary = "Update your own job post (RECRUITER)")
    public JobResponse updateJob(@PathVariable Long id, @Valid @RequestBody JobRequest request,
                                 @AuthenticationPrincipal UserDetails user) {
        return jobService.updateJob(id, request, user.getUsername());
    }

    @PatchMapping("/api/jobs/{id}/close")
    @PreAuthorize("hasRole('RECRUITER')")
    @Operation(summary = "Close your own job post so it stops accepting applications (RECRUITER)")
    public JobResponse closeJob(@PathVariable Long id, @AuthenticationPrincipal UserDetails user) {
        return jobService.closeJob(id, user.getUsername());
    }

    @GetMapping("/api/recruiter/jobs")
    @PreAuthorize("hasRole('RECRUITER')")
    @Operation(summary = "List the jobs you posted, open and closed (RECRUITER)")
    public PageResponse<JobResponse> myJobs(
            @AuthenticationPrincipal UserDetails user,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return jobService.getMyJobs(user.getUsername(), pageable);
    }
}
