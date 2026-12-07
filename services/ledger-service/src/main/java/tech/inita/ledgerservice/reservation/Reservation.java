package tech.inita.ledgerservice.reservation;


import jakarta.persistence.*;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "reservations")
@Getter
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "payment_id", nullable = false, updatable = false)
    private UUID paymentId;

    @Column(name = "available_account_id", nullable = false, updatable = false)
    private UUID availableAccountId;

    @Column(name = "reserved_account_id", nullable = false, updatable = false)
    private UUID reservedAccountId;

    @Column(name = "cash_account_id", nullable = false, updatable = false)
    private UUID cashAccountId;

    @Column(nullable = false, precision = 24, scale = 8, updatable = false)
    private BigDecimal amount;

    @Column(nullable = false, length = 3, updatable = false)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReservationStatus status;

    @Column(name = "reserve_journal_entry_id", nullable = false, updatable = false)
    private UUID reserveJournalEntryId;

    @Column(name = "capture_journal_entry_id")
    private UUID captureJournalEntryId;

    @Column(name = "release_journal_entry_id")
    private UUID releaseJournalEntryId;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant completedAt;

    protected Reservation() {
    }

    private Reservation(
            UUID paymentId,
            UUID availableAccountId,
            UUID reservedAccountId,
            UUID cashAccountId,
            BigDecimal amount,
            String currency,
            UUID reserveJournalEntryId,
            Instant createdAt
    ) {
        this.paymentId = Objects.requireNonNull(paymentId);
        this.availableAccountId = Objects.requireNonNull(availableAccountId);
        this.reservedAccountId = Objects.requireNonNull(reservedAccountId);
        this.cashAccountId = Objects.requireNonNull(cashAccountId);
        this.amount = Objects.requireNonNull(amount);
        this.currency = Objects.requireNonNull(currency);
        this.reserveJournalEntryId = Objects.requireNonNull(reserveJournalEntryId);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.status = ReservationStatus.RESERVED;

        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Reservation amount must be positive");
        }
    }

    public static Reservation create(
            UUID paymentId,
            UUID availableAccountId,
            UUID reservedAccountId,
            UUID cashAccountId,
            BigDecimal amount,
            String currency,
            UUID reserveJournalEntryId,
            Instant createdAt
    ) {
        return new Reservation(
                paymentId,
                availableAccountId,
                reservedAccountId,
                cashAccountId,
                amount,
                currency,
                reserveJournalEntryId,
                createdAt
        );
    }

    public void capture(UUID journalEntryId, Instant completedAt) {
        ensureReserved();

        this.captureJournalEntryId = Objects.requireNonNull(journalEntryId);
        this.completedAt = Objects.requireNonNull(completedAt);
        this.status = ReservationStatus.CAPTURED;
    }

    public void release(UUID journalEntryId, Instant completedAt) {
        ensureReserved();

        this.releaseJournalEntryId = Objects.requireNonNull(journalEntryId);
        this.completedAt = Objects.requireNonNull(completedAt);
        this.status = ReservationStatus.RELEASED;
    }

    private void ensureReserved() {
        if (status != ReservationStatus.RESERVED) {
            throw new IllegalStateException(
                    "Reservation cannot be completed from status: " + status
            );
        }
    }
}