package com.grocery.planner.model;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "household_members")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class HouseholdMember {

    @EmbeddedId
    private HouseholdMemberId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("userId")
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("householdId")
    @JoinColumn(name = "household_id")
    private Household household;

    @Column(nullable = false)
    private String role;

    @Column(name = "joined_at", nullable = false, updatable = false)
    private Instant joinedAt;

    @PrePersist
    void prePersist() {
        joinedAt = Instant.now();
    }

    @Embeddable
    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @EqualsAndHashCode
    public static class HouseholdMemberId implements Serializable {
        @Column(name = "user_id")
        private UUID userId;
        @Column(name = "household_id")
        private UUID householdId;
    }
}
