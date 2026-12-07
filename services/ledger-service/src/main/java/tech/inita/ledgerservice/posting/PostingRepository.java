package tech.inita.ledgerservice.posting;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tech.inita.ledgerservice.posting.projection.PostingProjection;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface PostingRepository extends JpaRepository<Posting, UUID> {
    List<Posting> findAllByJournalEntryId(UUID journalEntryId);
    List<Posting> findAllByJournalEntry_ReferenceId(UUID referenceId);

    @Query("""
        SELECT new tech.inita.ledgerservice.posting.projection.PostingProjection(
            p.id,
            p.journalEntryId,
            p.accountId,
            p.side,
            p.amount
        )
        FROM Posting p
        WHERE p.journalEntryId IN :journalEntryIds
        ORDER BY p.journalEntryId, p.id
        """)
    List<PostingProjection> findAllProjectedByJournalEntryIds(
            Collection<UUID> journalEntryIds
    );
}
