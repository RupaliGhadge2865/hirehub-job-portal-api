package com.rupali.hirehub.repository;

import com.rupali.hirehub.entity.JobApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    boolean existsByJobIdAndCandidateId(Long jobId, Long candidateId);

    Page<JobApplication> findByCandidateEmail(String email, Pageable pageable);

    Page<JobApplication> findByJobId(Long jobId, Pageable pageable);

    long countByJobId(Long jobId);
}
