package com.campusfix.repository;

import com.campusfix.model.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    Optional<Assignment> findByComplaintIdAndActiveTrue(Long complaintId);

    List<Assignment> findByComplaintIdOrderByAssignedAtDesc(Long complaintId);

    @Query("SELECT a FROM Assignment a JOIN FETCH a.complaint c JOIN FETCH c.category JOIN FETCH c.student st JOIN FETCH st.user " +
           "WHERE a.staff.id = :staffId AND a.active = true ORDER BY c.priorityScore DESC, a.assignedAt DESC")
    List<Assignment> findActiveByStaffId(@Param("staffId") Long staffId);

    @Query("SELECT a FROM Assignment a JOIN FETCH a.complaint c JOIN FETCH c.category JOIN FETCH c.student st JOIN FETCH st.user " +
           "WHERE a.staff.id = :staffId ORDER BY a.assignedAt DESC")
    List<Assignment> findAllByStaffId(@Param("staffId") Long staffId);
}
