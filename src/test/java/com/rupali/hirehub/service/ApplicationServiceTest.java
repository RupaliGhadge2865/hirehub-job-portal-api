package com.rupali.hirehub.service;

import com.rupali.hirehub.dto.ApplicationResponse;
import com.rupali.hirehub.dto.ApplyRequest;
import com.rupali.hirehub.entity.*;
import com.rupali.hirehub.exception.BadRequestException;
import com.rupali.hirehub.exception.DuplicateResourceException;
import com.rupali.hirehub.repository.JobApplicationRepository;
import com.rupali.hirehub.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private JobApplicationRepository applicationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private JobService jobService;

    @InjectMocks
    private ApplicationService applicationService;

    private User recruiter;
    private User candidate;
    private Job job;

    @BeforeEach
    void setUp() {
        recruiter = new User("Asha Recruiter", "asha@company.com", "hash", Role.RECRUITER);
        recruiter.setId(1L);
        candidate = new User("Rupali Ghadge", "rupali@example.com", "hash", Role.CANDIDATE);
        candidate.setId(2L);

        job = new Job();
        job.setId(10L);
        job.setTitle("Java Developer");
        job.setCompany("Acme Tech");
        job.setStatus(JobStatus.OPEN);
        job.setPostedBy(recruiter);
    }

    @Test
    void apply_toOpenJob_savesApplicationWithAppliedStatus() {
        when(jobService.findJob(10L)).thenReturn(job);
        when(userRepository.findByEmail("rupali@example.com")).thenReturn(Optional.of(candidate));
        when(applicationRepository.existsByJobIdAndCandidateId(10L, 2L)).thenReturn(false);
        when(applicationRepository.save(any(JobApplication.class))).thenAnswer(inv -> inv.getArgument(0));

        ApplicationResponse response = applicationService.apply(10L, new ApplyRequest("Keen to join"), "rupali@example.com");

        assertThat(response.status()).isEqualTo(ApplicationStatus.APPLIED);
        assertThat(response.jobTitle()).isEqualTo("Java Developer");
        assertThat(response.candidateEmail()).isEqualTo("rupali@example.com");
    }

    @Test
    void apply_twiceToSameJob_isRejectedAsDuplicate() {
        when(jobService.findJob(10L)).thenReturn(job);
        when(userRepository.findByEmail("rupali@example.com")).thenReturn(Optional.of(candidate));
        when(applicationRepository.existsByJobIdAndCandidateId(10L, 2L)).thenReturn(true);

        assertThatThrownBy(() -> applicationService.apply(10L, null, "rupali@example.com"))
                .isInstanceOf(DuplicateResourceException.class);
        verify(applicationRepository, never()).save(any());
    }

    @Test
    void apply_toClosedJob_isRejected() {
        job.setStatus(JobStatus.CLOSED);
        when(jobService.findJob(10L)).thenReturn(job);

        assertThatThrownBy(() -> applicationService.apply(10L, null, "rupali@example.com"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void updateStatus_byRecruiterWhoDidNotPostJob_isDenied() {
        JobApplication application = new JobApplication();
        application.setId(5L);
        application.setJob(job);
        application.setCandidate(candidate);
        when(applicationRepository.findById(5L)).thenReturn(Optional.of(application));

        assertThatThrownBy(() -> applicationService.updateStatus(5L, ApplicationStatus.HIRED, "other@company.com"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void updateStatus_byOwner_changesStatus() {
        JobApplication application = new JobApplication();
        application.setId(5L);
        application.setJob(job);
        application.setCandidate(candidate);
        when(applicationRepository.findById(5L)).thenReturn(Optional.of(application));

        ApplicationResponse response = applicationService.updateStatus(5L, ApplicationStatus.SHORTLISTED, "asha@company.com");

        assertThat(response.status()).isEqualTo(ApplicationStatus.SHORTLISTED);
    }
}
