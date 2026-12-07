package tech.inita.ledgerservice.reservation;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tech.inita.ledgerservice.reservation.projection.ReservationResponseProjection;

import java.util.Optional;
import java.util.UUID;

public interface ReservationRepository extends JpaRepository<Reservation, UUID> {

    Optional<Reservation> findByPaymentId(UUID paymentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reservation r where r.id = :id")
    Optional<Reservation> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
        select new tech.inita.ledgerservice.reservation.projection.ReservationResponseProjection(
            r.id as id,
            r.paymentId as paymentId,
            r.availableAccountId as availableAccountId,
            r.status as status,
            r.amount as amount,
            r.currency as currency,
            r.reserveJournalEntryId as reserveJournalEntryId,
            r.captureJournalEntryId as captureJournalEntryId,
            r.releaseJournalEntryId as releaseJournalEntryId,
            r.createdAt as createdAt)
        from Reservation r
        where r.id = :id
        """)
    Optional<ReservationResponseProjection> findResponseById(@Param("id") UUID id);
}