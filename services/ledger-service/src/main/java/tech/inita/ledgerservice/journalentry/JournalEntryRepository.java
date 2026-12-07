package tech.inita.ledgerservice.journalentry;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tech.inita.ledgerservice.journalentry.projection.JournalEntryProjection;

import java.util.Optional;
import java.util.UUID;

public interface JournalEntryRepository extends JpaRepository<JournalEntry, UUID> {
    Optional<JournalEntry> findByReferenceTypeAndReferenceId(
            String referenceType,
            UUID referenceId
    );

    @Query("""
            SELECT new tech.inita.ledgerservice.journalentry.projection.JournalEntryProjection(
                j.id,
                j.entryType,
                j.status,
                j.currency,
                j.referenceType,
                j.referenceId,
                j.reversesEntry.id,
                j.description,
                j.createdAt,
                j.postedAt
            )
            FROM JournalEntry j
            LEFT JOIN j.reversesEntry reversed
            WHERE j.id = :id
            """)
    Optional<JournalEntryProjection> findProjectionById( @Param("id") UUID id);

    @Query(
            value = """
                SELECT new tech.inita.ledgerservice.journalentry.projection.JournalEntryProjection(
                    j.id,
                    j.entryType,
                    j.status,
                    j.currency,
                    j.referenceType,
                    j.referenceId,
                    j.reversesEntry.id,
                    j.description,
                    j.createdAt,
                    j.postedAt
                )
                FROM JournalEntry j
                LEFT JOIN j.reversesEntry reversed
                """,
            countQuery = """
                SELECT COUNT(j)
                FROM JournalEntry j
                """
    )
    Page<JournalEntryProjection> findAllProjected(Pageable pageable);
}
