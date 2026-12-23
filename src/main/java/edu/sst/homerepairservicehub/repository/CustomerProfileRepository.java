package edu.sst.homerepairservicehub.repository;

import edu.sst.homerepairservicehub.entity.CustomerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CustomerProfileRepository extends JpaRepository<CustomerProfile, Long> {

    // Derived query: Spring builds "where lower(email) = lower(?)" from the method name.
    Optional<CustomerProfile> findByEmailIgnoreCase(String email);

    // Joins the tags table and compares whole tags case-insensitively.
    // DISTINCT makes sure each profile appears once even if the join matches more than one row.
    @Query("""
            select distinct p from CustomerProfile p
            join p.tags t
            where lower(t) = lower(:tag)
            order by p.id
            """)
    List<CustomerProfile> findDistinctByTag(@Param("tag") String tag);
}
