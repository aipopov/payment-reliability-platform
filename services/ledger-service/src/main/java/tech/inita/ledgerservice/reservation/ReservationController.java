package tech.inita.ledgerservice.reservation;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tech.inita.ledgerservice.LedgerHttpHeaders;
import tech.inita.ledgerservice.reservation.command.CreateReservationCommand;
import tech.inita.ledgerservice.reservation.dto.CreateReservationRequest;
import tech.inita.ledgerservice.reservation.dto.ReservationOperationResponse;
import tech.inita.ledgerservice.reservation.dto.ReservationResponse;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/internal/v1/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    @PostMapping("")
    public ResponseEntity<ReservationResponse> reserve(
            @Valid @RequestBody CreateReservationRequest request,
            @RequestHeader(LedgerHttpHeaders.IDEMPOTENCY_KEY_HEADER) @NotBlank String idempotencyKey
    ) {
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(
                        ReservationResponse.from(
                                reservationService.createReservation(
                                        CreateReservationCommand.from(request), idempotencyKey
                                )
                        )
                );
    }

    @PostMapping("/{reservationId}/capture")
    public ResponseEntity<ReservationOperationResponse> capture(
            @RequestHeader(LedgerHttpHeaders.IDEMPOTENCY_KEY_HEADER) @NotBlank String idempotencyKey,
            @PathVariable("reservationId") UUID reservationId
    ) {
        Reservation reservation = reservationService.captureReservation(reservationId, idempotencyKey);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(ReservationOperationResponse.from(reservation, reservation.getCaptureJournalEntryId()));
    }

    @PostMapping("/{reservationId}/release")
    public ResponseEntity<ReservationOperationResponse> release(
            @RequestHeader(LedgerHttpHeaders.IDEMPOTENCY_KEY_HEADER) @NotBlank String idempotencyKey,
            @NotNull @PathVariable("reservationId") UUID reservationId
    ) {
        Reservation reservation = reservationService.releaseReservation(reservationId, idempotencyKey);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(ReservationOperationResponse.from(reservation, reservation.getReleaseJournalEntryId()));
    }

    @GetMapping("/{reservationId}")
    public ResponseEntity<ReservationResponse> getById(
            @PathVariable("reservationId") UUID reservationId
    ) {
        return ResponseEntity.ok(reservationService.getById(reservationId));
    }
}
