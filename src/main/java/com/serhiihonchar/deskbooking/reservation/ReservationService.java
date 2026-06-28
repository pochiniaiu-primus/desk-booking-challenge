package com.serhiihonchar.deskbooking.reservation;

import com.serhiihonchar.deskbooking.common.dto.PageResponse;
import com.serhiihonchar.deskbooking.common.exception.ConflictException;
import com.serhiihonchar.deskbooking.common.exception.ResourceNotFoundException;
import com.serhiihonchar.deskbooking.desk.Desk;
import com.serhiihonchar.deskbooking.desk.DeskRepository;
import com.serhiihonchar.deskbooking.reservation.dto.CreateReservationRequest;
import com.serhiihonchar.deskbooking.reservation.dto.ReservationResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final DeskRepository deskRepository;

    public ReservationService(
            ReservationRepository reservationRepository,
            DeskRepository deskRepository
    ) {
        this.reservationRepository = reservationRepository;
        this.deskRepository = deskRepository;
    }

    @Transactional
    public ReservationResponse createReservation(
            String userId,
            CreateReservationRequest request
    ) {
        String normalizedUserId = normalizeUserId(userId);

        Desk desk = deskRepository.findByIdWithDetails(request.deskId())
                .orElseThrow(() -> new ResourceNotFoundException("Desk", request.deskId()));

        ensureDeskIsActive(desk);
        ensureDeskIsAvailable(desk, request);
        ensureUserHasNoReservationForDate(normalizedUserId, request);

        Reservation reservation = new Reservation(
                desk,
                normalizedUserId,
                request.bookingDate()
        );

        try {
            Reservation savedReservation = reservationRepository.saveAndFlush(reservation);
            return ReservationResponse.from(savedReservation);
        } catch (DataIntegrityViolationException exception) {
            // Database unique indexes are the final safety net against race conditions.
            // If two users try to reserve the same desk at the same time, one transaction may fail here.
            throw new ConflictException(
                    "The requested reservation conflicts with an existing active reservation.",
                    exception
            );
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<ReservationResponse> getUserReservations(
            String userId,
            ReservationStatus status,
            int page,
            int size
    ) {
        String normalizedUserId = normalizeUserId(userId);

        PageRequest pageRequest = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "bookingDate")
                        .and(Sort.by(Sort.Direction.DESC, "createdAt"))
        );

        Page<Reservation> reservations = reservationRepository.findUserReservations(
                normalizedUserId,
                status,
                pageRequest
        );

        Page<ReservationResponse> responsePage = reservations.map(ReservationResponse::from);

        return PageResponse.from(responsePage);
    }

    @Transactional
    public ReservationResponse cancelReservation(String userId, Long reservationId) {
        String normalizedUserId = normalizeUserId(userId);

        Reservation reservation = reservationRepository.findByIdAndUserIdWithDetails(
                        reservationId,
                        normalizedUserId
                )
                .orElseThrow(() -> new ResourceNotFoundException("Reservation", reservationId));

        ensureReservationCanBeCancelled(reservation);

        reservation.cancel();

        return ReservationResponse.from(reservation);
    }

    private String normalizeUserId(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("User id must not be blank.");
        }

        return userId.trim();
    }

    private void ensureDeskIsActive(Desk desk) {
        if (!desk.isActive()) {
            throw new ConflictException("Desk is not active and cannot be reserved.");
        }
    }

    private void ensureDeskIsAvailable(
            Desk desk,
            CreateReservationRequest request
    ) {
        boolean deskAlreadyReserved = reservationRepository.existsByDesk_IdAndBookingDateAndStatus(
                desk.getId(),
                request.bookingDate(),
                ReservationStatus.ACTIVE
        );

        if (deskAlreadyReserved) {
            throw new ConflictException("Desk is already reserved for this date.");
        }
    }

    private void ensureUserHasNoReservationForDate(
            String userId,
            CreateReservationRequest request
    ) {
        boolean userAlreadyHasReservation = reservationRepository.existsByUserIdAndBookingDateAndStatus(
                userId,
                request.bookingDate(),
                ReservationStatus.ACTIVE
        );

        if (userAlreadyHasReservation) {
            throw new ConflictException("User already has an active reservation for this date.");
        }
    }

    private void ensureReservationCanBeCancelled(Reservation reservation) {
        if (!reservation.isActive()) {
            throw new ConflictException("Reservation is already cancelled.");
        }

        // Business rule from US-005:
        // past reservations must not be changed anymore.
        // Today is still allowed because the reservation is not in the past yet.
        if (reservation.getBookingDate().isBefore(LocalDate.now())) {
            throw new ConflictException("Past reservations cannot be cancelled.");
        }
    }
}