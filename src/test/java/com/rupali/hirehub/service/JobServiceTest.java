package com.rupali.hirehub.service;

import com.rupali.hirehub.dto.JobRequest;
import com.rupali.hirehub.dto.JobResponse;
import com.rupali.hirehub.entity.*;
import com.rupali.hirehub.exception.BadRequestException;
import com.rupali.hirehub.exception.ResourceNotFoundException;
import com.rupali.hirehub.repository.JobRepository;
import com.rupali.hirehub.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
class JobServiceTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private JobService jobService;

    private User recruiter;
    private JobRequest request;

    @BeforeEach
    void setUp() {
        recruiter = new User("Asha Recruiter", "asha@company.com", "hash", Role.RECRUITER);
        recruiter.setId(1L);
        request = new JobRequest("Java Developer", "Build REST APIs with Spring Boot", "Acme Tech",
                "Pune", 300000, 500000, JobType.FULL_TIME);
    }

    @Test
    void createJob_setsOwnerAndOpenStatus() {
        when(userRepository.findByEmail("asha@company.com")).thenReturn(Optional.of(recruiter));
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> inv.getArgument(0));

        JobResponse response = jobService.createJob(request, "asha@company.com");

        ArgumentCaptor<Job> saved = ArgumentCaptor.forClass(Job.class);
        verify(jobRepository).save(saved.capture());
        assertThat(saved.getValue().getPostedBy()).isEqualTo(recruiter);
        assertThat(saved.getValue().getStatus()).isEqualTo(JobStatus.OPEN);
        assertThat(response.title()).isEqualTo("Java Developer");
        assertThat(response.postedBy()).isEqualTo("Asha Recruiter");
    }

    @Test
    void createJob_withMinSalaryAboveMax_isRejected() {
        JobRequest bad = new JobRequest("Java Developer", "desc", "Acme", "Pune", 900000, 100000, JobType.FULL_TIME);

        assertThatThrownBy(() -> jobService.createJob(bad, "asha@company.com"))
                .isInstanceOf(BadRequestException.class);
        verify(jobRepository, never()).save(any());
    }

    @Test
    void updateJob_byAnotherRecruiter_isDenied() {
        Job job = new Job();
        job.setId(10L);
        job.setPostedBy(recruiter);
        when(jobRepository.findById(10L)).thenReturn(Optional.of(job));

        assertThatThrownBy(() -> jobService.updateJob(10L, request, "someone.else@company.com"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void closeJob_byOwner_setsStatusClosed() {
        Job job = new Job();
        job.setId(10L);
        job.setTitle("Java Developer");
        job.setPostedBy(recruiter);
        job.setStatus(JobStatus.OPEN);
        when(jobRepository.findById(10L)).thenReturn(Optional.of(job));

        JobResponse response = jobService.closeJob(10L, "asha@company.com");

        assertThat(response.status()).isEqualTo(JobStatus.CLOSED);
    }

    @Test
    void getJob_whenMissing_throwsNotFound() {
        when(jobRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> jobService.getJob(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }
}
