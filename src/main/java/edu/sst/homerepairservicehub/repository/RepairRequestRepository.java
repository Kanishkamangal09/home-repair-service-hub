package edu.sst.homerepairservicehub.repository;

import edu.sst.homerepairservicehub.entity.RepairRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RepairRequestRepository extends JpaRepository<RepairRequest, Long> {

    // Joins the tags table and compares whole tags case-insensitively.
    // DISTINCT makes sure each request appears once even if the join matches more than one row.
    @Query("""
            select distinct r from RepairRequest r
            join r.tags t
            where lower(t) = lower(:tag)
            order by r.id
            """)
    List<RepairRequest> findDistinctByTag(@Param("tag") String tag);

    // Derived query: "owner_Id" means the id field of the owner relationship.
    List<RepairRequest> findByOwner_Id(Long ownerId);
}
