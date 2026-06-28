package org.com.paycore.ledger;

import jakarta.persistence.*;
import lombok.*; import java.math.BigDecimal;
import java.time.Instant;

/** * One half of a money movement. Append-only: once written, a LedgerEntry is * never updated or deleted. Reversals are expressed as new, opposite entries. */
@Entity
@Table(name = "ledger_entries")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class LedgerEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "transaction_id", nullable = false)
    private Long transactionId;
    @Column(name = "account_id", nullable = false)
    private Long accountId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EntryDirection direction;
    @Column(nullable = false)
    private BigDecimal amount;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null)
            createdAt = Instant.now();
    }
}