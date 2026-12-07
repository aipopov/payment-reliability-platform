CREATE TABLE reservations (
                              id UUID PRIMARY KEY,
                              payment_id UUID NOT NULL,
                              available_account_id UUID NOT NULL,
                              reserved_account_id UUID NOT NULL,
                              cash_account_id UUID NOT NULL,
                              amount NUMERIC(24, 8) NOT NULL,
                              currency VARCHAR(3) NOT NULL,
                              status VARCHAR(20) NOT NULL,
                              reserve_journal_entry_id UUID NOT NULL,
                              capture_journal_entry_id UUID,
                              release_journal_entry_id UUID,
                              created_at TIMESTAMPTZ NOT NULL,
                              completed_at TIMESTAMPTZ,

                              CONSTRAINT uq_reservations_payment_id
                                  UNIQUE (payment_id),

                              CONSTRAINT chk_reservations_amount
                                  CHECK (amount > 0),

                              CONSTRAINT chk_reservations_status
                                  CHECK (
                                      (status = 'RESERVED'
                                          AND capture_journal_entry_id IS NULL
                                          AND release_journal_entry_id IS NULL
                                          AND completed_at IS NULL)
                                          OR
                                      (status = 'CAPTURED'
                                          AND capture_journal_entry_id IS NOT NULL
                                          AND release_journal_entry_id IS NULL
                                          AND completed_at IS NOT NULL)
                                          OR
                                      (status = 'RELEASED'
                                          AND capture_journal_entry_id IS NULL
                                          AND release_journal_entry_id IS NOT NULL
                                          AND completed_at IS NOT NULL)
                                      )
);

CREATE INDEX idx_reservations_account_id ON reservations (available_account_id);