package com.rupali.hirehub.controller;

import com.rupali.hirehub.dto.ApplicationResponse;
import com.rupali.hirehub.dto.ApplyRequest;
import com.rupali.hirehub.dto.PageResponse;
import com.rupali.hirehub.dto.StatusUpdateRequest;
import com.rupali.hirehub.service.ApplicationService;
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
@Tag(name = "Applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping("/api/jobs/{jobId}/applications")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Apply to an open job (CANDIDATE)")
    public ApplicationResponse apply(@PathVariable Long jobId,
                                     @Valid @RequestBody(required = false) ApplyRequest request,
                                     @AuthenticationPrincipal UserDetails user) {
        return applicationService.apply(jobId, request, user.getUsername());
    }

    @GetMapping("/api/applications/me")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "List your own applications and their status (CANDIDATE)")
    public PageResponse<ApplicationResponse> myApplications(
            @AuthenticationPrincipal UserDetails user,
            @PageableDefault(size = 10, sort = "appliedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return applicationService.getMyApplications(user.getUsername(), pageable);
    }

    @GetMapping("/api/jobs/{jobId}/applications")
    @PreAuthorize("hasRole('RECRUITER')")
    @Operation(summary = "List applications for a job you posted (RECRUITER)")
    public PageResponse<ApplicationResponse> applicationsForJob(
            @PathVariable Long jobId,
            @AuthenticationPrincipal UserDetails user,
            @PageableDefault(size = 10, sort = "appliedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return applicationService.getApplicationsForJob(jobId, user.getUsername(), pageable);
    }

    @PatchMapping("/api/applications/{id}/status")
    @PreAuthorize("hasRole('RECRUITER')")
    @Operation(summary = "Shortlist, reject or hire a candidate (RECRUITER)")
    public ApplicationResponse updateStatus(@PathVariable Long id,
                                            @Valid @RequestBody StatusUpdateRequest request,
                                            @AuthenticationPrincipal UserDetails user) {
        return applicationService.updateStatus(id, request.status(), user.getUsername());
    }
}
