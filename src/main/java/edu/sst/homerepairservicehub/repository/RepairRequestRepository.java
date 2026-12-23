package edu.sst.homerepairservicehub.repository;

import edu.sst.homerepairservicehub.entity.RepairRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RepairRequestRepository extends JpaRepository<RepairRequest, Long> {

    // Paged findAll(Pageable) is inherited from JpaRepository.

    // Joins the tags table and compares whole tags case-insensitively. DISTINCT returns each request once.
    // The Pageable adds ORDER BY / LIMIT / OFFSET; countQuery counts distinct requests so the totals are right.
    @Query(value = """
            select distinct r from RepairRequest r
            join r.tags t
            where lower(t) = lower(:tag)
            """,
            countQuery = """
            select count(distinct r) from RepairRequest r
            join r.tags t
            where lower(t) = lower(:tag)
            """)
    Page<RepairRequest> findDistinctByTag(@Param("tag") String tag, Pageable pageable);

    // Derived query: "owner_Id" means the id field of the owner relationship.
    Page<RepairRequest> findByOwner_Id(Long ownerId, Pageable pageable);
}
