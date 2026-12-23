package edu.sst.homerepairservicehub.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;

/**
 * A repair job posted by a customer (exposed by the API as a "listing").
 */
@Entity
@Table(name = "repair_requests")
public class RepairRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(nullable = false, length = 1000)
    private String description;

    // Repair category tags such as "plumbing".
    @ElementCollection
    @CollectionTable(name = "repair_request_tags", joinColumns = @JoinColumn(name = "repair_request_id"))
    @Column(name = "tag", nullable = false, length = 50)
    private Set<String> tags = new HashSet<>();

    // Many requests belong to one customer. The customer_id column is a foreign key to
    // customer_profiles, so every request must point at a profile that exists.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private CustomerProfile owner;

    // JPA needs a no-argument constructor.
    protected RepairRequest() {
    }

    public RepairRequest(String title, String description, Set<String> tags, CustomerProfile owner) {
        this.title = title;
        this.description = description;
        this.tags = new HashSet<>(tags);
        this.owner = owner;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Set<String> getTags() {
        return tags;
    }

    public void setTags(Set<String> tags) {
        // Change the existing collection instead of replacing it, so Hibernate tracks it properly.
        this.tags.clear();
        this.tags.addAll(tags);
    }

    public CustomerProfile getOwner() {
        return owner;
    }

    public void setOwner(CustomerProfile owner) {
        this.owner = owner;
    }
}
