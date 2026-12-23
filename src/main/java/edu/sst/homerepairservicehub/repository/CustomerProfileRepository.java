package edu.sst.homerepairservicehub.repository;

import edu.sst.homerepairservicehub.entity.CustomerProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CustomerProfileRepository extends JpaRepository<CustomerProfile, Long> {

    // Paged findAll(Pageable) is inherited from JpaRepository.

    // Derived query: Spring builds "where lower(email) = lower(?)" from the method name.
    Optional<CustomerProfile> findByEmailIgnoreCase(String email);

    // Joins the tags table and compares whole tags case-insensitively. DISTINCT returns each profile once.
    // The Pageable adds ORDER BY / LIMIT / OFFSET; countQuery counts distinct profiles so the totals are right.
    @Query(value = """
            select distinct p from CustomerProfile p
            join p.tags t
            where lower(t) = lower(:tag)
            """,
            countQuery = """
            select count(distinct p) from CustomerProfile p
            join p.tags t
            where lower(t) = lower(:tag)
            """)
    Page<CustomerProfile> findDistinctByTag(@Param("tag") String tag, Pageable pageable);
}
