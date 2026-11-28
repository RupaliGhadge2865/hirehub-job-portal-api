package com.rupali.hirehub.repository;

import com.rupali.hirehub.entity.Job;
import com.rupali.hirehub.entity.JobStatus;
import com.rupali.hirehub.entity.JobType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JobRepository extends JpaRepository<Job, Long> {

    /**
     * Search jobs by status with optional filters. A null filter is ignored,
     * so one query covers "all open jobs" and any combination of filters.
     * JOIN FETCH is not used here because it does not combine with pagination;
     * postedBy is fetched in a batch instead (see hibernate.default_batch_fetch_size).
     */
    @Query("""
            SELECT j FROM Job j
            WHERE j.status = :status
              AND (:keyword IS NULL
                   OR LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(j.company) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:location IS NULL OR LOWER(j.location) LIKE LOWER(CONCAT('%', :location, '%')))
              AND (:jobType IS NULL OR j.jobType = :jobType)
            """)
    Page<Job> search(@Param("status") JobStatus status,
                     @Param("keyword") String keyword,
                     @Param("location") String location,
                     @Param("jobType") JobType jobType,
                     Pageable pageable);

    Page<Job> findByPostedByEmail(String email, Pageable pageable);
}
