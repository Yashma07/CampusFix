package com.campusfix.repository;

import com.campusfix.model.Complaint;
import com.campusfix.model.ComplaintPriority;
import com.campusfix.model.ComplaintStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {

    Optional<Complaint> findByTicketCode(String ticketCode);

    List<Complaint> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    List<Complaint> findAllByOrderByCreatedAtDesc();

    List<Complaint> findTop8ByOrderByCreatedAtDesc();

    long countByStatus(ComplaintStatus status);

    long countByStatusIn(List<ComplaintStatus> statuses);

    long countByPriorityInAndStatusNotIn(List<ComplaintPriority> priorities, List<ComplaintStatus> excludedStatuses);

    @Query("SELECT c FROM Complaint c JOIN FETCH c.category cat JOIN FETCH c.student st JOIN FETCH st.user " +
           "WHERE (:q IS NULL OR :q = '' OR LOWER(c.title) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "   OR LOWER(c.description) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "   OR LOWER(c.ticketCode) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "   OR LOWER(c.roomNumber) LIKE LOWER(CONCAT('%', :q, '%'))) " +
           "AND (:categoryId IS NULL OR cat.id = :categoryId) " +
           "AND (:building IS NULL OR :building = '' OR c.building = :building) " +
           "AND (:status IS NULL OR c.status = :status) " +
           "AND (:priority IS NULL OR c.priority = :priority) " +
           "ORDER BY c.createdAt DESC")
    List<Complaint> searchComplaints(
            @Param("q") String q,
            @Param("categoryId") Long categoryId,
            @Param("building") String building,
            @Param("status") ComplaintStatus status,
            @Param("priority") ComplaintPriority priority
    );

    @Query("SELECT c FROM Complaint c WHERE c.category.id = :categoryId " +
           "AND LOWER(c.building) = LOWER(:building) " +
           "AND c.status NOT IN ('RESOLVED', 'REJECTED')")
    List<Complaint> findOpenByCategoryAndBuilding(
            @Param("categoryId") Long categoryId,
            @Param("building") String building
    );

    @Query("SELECT c.category.name, COUNT(c) FROM Complaint c GROUP BY c.category.name ORDER BY COUNT(c) DESC")
    List<Object[]> countGroupedByCategory();

    @Query("SELECT c.building, COUNT(c) FROM Complaint c GROUP BY c.building ORDER BY COUNT(c) DESC")
    List<Object[]> countGroupedByBuilding();

    @Query("SELECT c FROM Complaint c WHERE c.status = 'RESOLVED' AND c.resolvedAt IS NOT NULL")
    List<Complaint> findResolvedWithTimestamps();

    @Query("SELECT DISTINCT c.building FROM Complaint c ORDER BY c.building ASC")
    List<String> findDistinctBuildings();
}
