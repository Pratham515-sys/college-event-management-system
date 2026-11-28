package com.college.events.repository;

import com.college.events.model.EventApproval;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EventApprovalRepository extends JpaRepository<EventApproval, Long> {
    Optional<EventApproval> findByEventId(Long eventId);
    List<EventApproval> findByStatus(EventApproval.ApprovalStatus status);
    List<EventApproval> findByStatusOrderBySubmittedAtAsc(EventApproval.ApprovalStatus status);
    List<EventApproval> findAllByOrderBySubmittedAtDesc();
    List<EventApproval> findByReviewedById(Long adminId);
    long countByStatus(EventApproval.ApprovalStatus status);
}
