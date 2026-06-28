package com.serhiihonchar.deskbooking.reservation;

import com.serhiihonchar.deskbooking.common.dto.PageResponse;
import com.serhiihonchar.deskbooking.common.exception.ConflictException;
import com.serhiihonchar.deskbooking.common.exception.ResourceNotFoundException;
import com.serhiihonchar.deskbooking.desk.Desk;
import com.serhiihonchar.deskbooking.desk.DeskFeature;
import com.serhiihonchar.deskbooking.desk.DeskRepository;
import com.serhiihonchar.deskbooking.location.Location;
import com.serhiihonchar.deskbooking.reservation.dto.CreateReservationRequest;
import com.serhiihonchar.deskbooking.reservation.dto.ReservationResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private DeskRepository deskRepository;

    @InjectMocks
    private ReservationService reservationService;

    @Test
    void createReservation_createsActiveReservation_whenDeskIsAvailable() {
        Desk desk = createDesk();
        LocalDate bookingDate = LocalDate.now().plusDays(7);
        CreateReservationRequest request = new CreateReservationRequest(1L, bookingDate);

        when(deskRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(desk));
        when(reservationRepository.existsByDesk_IdAndBookingDateAndStatus(
                1L,
                bookingDate,
                ReservationStatus.ACTIVE
        )).thenReturn(false);
        when(reservationRepository.existsByUserIdAndBookingDateAndStatus(
                "serhii",
                bookingDate,
                ReservationStatus.ACTIVE
        )).thenReturn(false);
        when(reservationRepository.saveAndFlush(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ReservationResponse response = reservationService.createReservation(
                "  serhii  ",
                request
        );

        assertThat(response.userId()).isEqualTo("serhii");
        assertThat(response.bookingDate()).isEqualTo(bookingDate);
        assertThat(response.status()).isEqualTo(ReservationStatus.ACTIVE);
        assertThat(response.cancelledAt()).isNull();
        assertThat(response.desk().id()).isEqualTo(1L);

        ArgumentCaptor<Reservation> reservationCaptor = ArgumentCaptor.forClass(Reservation.class);
        verify(reservationRepository).saveAndFlush(reservationCaptor.capture());

        Reservation savedReservation = reservationCaptor.getValue();

        assertThat(savedReservation.getUserId()).isEqualTo("serhii");
        assertThat(savedReservation.getBookingDate()).isEqualTo(bookingDate);
        assertThat(savedReservation.getStatus()).isEqualTo(ReservationStatus.ACTIVE);
        assertThat(savedReservation.getCreatedAt()).isNotNull();
    }

    @Test
    void createReservation_throwsNotFound_whenDeskDoesNotExist() {
        CreateReservationRequest request = new CreateReservationRequest(
                999L,
                LocalDate.now().plusDays(7)
        );

        when(deskRepository.findByIdWithDetails(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.createReservation("serhii", request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Desk with id 999 was not found.");

        verify(reservationRepository, never()).saveAndFlush(any());
    }

    @Test
    void createReservation_throwsConflict_whenDeskIsInactive() {
        Desk desk = createDesk();
        desk.setActive(false);

        CreateReservationRequest request = new CreateReservationRequest(
                1L,
                LocalDate.now().plusDays(7)
        );

        when(deskRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(desk));

        assertThatThrownBy(() -> reservationService.createReservation("serhii", request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Desk is not active and cannot be reserved.");

        verify(reservationRepository, never()).saveAndFlush(any());
    }

    @Test
    void createReservation_throwsConflict_whenDeskIsAlreadyReserved() {
        Desk desk = createDesk();
        LocalDate bookingDate = LocalDate.now().plusDays(7);
        CreateReservationRequest request = new CreateReservationRequest(1L, bookingDate);

        when(deskRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(desk));
        when(reservationRepository.existsByDesk_IdAndBookingDateAndStatus(
                1L,
                bookingDate,
                ReservationStatus.ACTIVE
        )).thenReturn(true);

        assertThatThrownBy(() -> reservationService.createReservation("serhii", request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Desk is already reserved for this date.");

        verify(reservationRepository, never()).saveAndFlush(any());
    }

    @Test
    void createReservation_throwsConflict_whenUserAlreadyHasReservationForDate() {
        Desk desk = createDesk();
        LocalDate bookingDate = LocalDate.now().plusDays(7);
        CreateReservationRequest request = new CreateReservationRequest(1L, bookingDate);

        when(deskRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(desk));
        when(reservationRepository.existsByDesk_IdAndBookingDateAndStatus(
                1L,
                bookingDate,
                ReservationStatus.ACTIVE
        )).thenReturn(false);
        when(reservationRepository.existsByUserIdAndBookingDateAndStatus(
                "serhii",
                bookingDate,
                ReservationStatus.ACTIVE
        )).thenReturn(true);

        assertThatThrownBy(() -> reservationService.createReservation("serhii", request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("User already has an active reservation for this date.");

        verify(reservationRepository, never()).saveAndFlush(any());
    }

    @Test
    void createReservation_throwsConflict_whenDatabaseConstraintFails() {
        Desk desk = createDesk();
        LocalDate bookingDate = LocalDate.now().plusDays(7);
        CreateReservationRequest request = new CreateReservationRequest(1L, bookingDate);

        when(deskRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(desk));
        when(reservationRepository.existsByDesk_IdAndBookingDateAndStatus(
                1L,
                bookingDate,
                ReservationStatus.ACTIVE
        )).thenReturn(false);
        when(reservationRepository.existsByUserIdAndBookingDateAndStatus(
                "serhii",
                bookingDate,
                ReservationStatus.ACTIVE
        )).thenReturn(false);
        when(reservationRepository.saveAndFlush(any(Reservation.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate key"));

        assertThatThrownBy(() -> reservationService.createReservation("serhii", request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("The requested reservation conflicts with an existing active reservation.");
    }

    @Test
    void getUserReservations_returnsPagedReservationResponses() {
        Reservation reservation = createReservation();
        Page<Reservation> reservationPage = new PageImpl<>(
                List.of(reservation),
                Pageable.ofSize(20),
                1
        );

        when(reservationRepository.findUserReservations(
                eq("serhii"),
                eq(ReservationStatus.ACTIVE),
                any(Pageable.class)
        )).thenReturn(reservationPage);

        PageResponse<ReservationResponse> response = reservationService.getUserReservations(
                "  serhii  ",
                ReservationStatus.ACTIVE,
                0,
                20
        );

        assertThat(response.content()).hasSize(1);
        assertThat(response.content().get(0).userId()).isEqualTo("serhii");
        assertThat(response.content().get(0).status()).isEqualTo(ReservationStatus.ACTIVE);
        assertThat(response.page()).isZero();
        assertThat(response.size()).isEqualTo(20);
        assertThat(response.totalElements()).isEqualTo(1);
    }

    @Test
    void cancelReservation_cancelsActiveReservationOwnedByUser() {
        Reservation reservation = createReservation();

        when(reservationRepository.findByIdAndUserIdWithDetails(4L, "serhii"))
                .thenReturn(Optional.of(reservation));

        ReservationResponse response = reservationService.cancelReservation(
                "  serhii  ",
                4L
        );

        assertThat(response.status()).isEqualTo(ReservationStatus.CANCELLED);
        assertThat(response.cancelledAt()).isNotNull();

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CANCELLED);
        assertThat(reservation.getCancelledAt()).isNotNull();
    }

    @Test
    void cancelReservation_throwsNotFound_whenReservationDoesNotExistForUser() {
        when(reservationRepository.findByIdAndUserIdWithDetails(999L, "serhii"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.cancelReservation("serhii", 999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Reservation with id 999 was not found.");
    }

    @Test
    void cancelReservation_throwsConflict_whenReservationIsAlreadyCancelled() {
        Reservation reservation = createReservation();
        reservation.cancel();

        when(reservationRepository.findByIdAndUserIdWithDetails(4L, "serhii"))
                .thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> reservationService.cancelReservation("serhii", 4L))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Reservation is already cancelled.");
    }

    @Test
    void cancelReservation_throwsConflict_whenReservationIsInPast() {
        Reservation reservation = createReservation(LocalDate.now().minusDays(1));

        when(reservationRepository.findByIdAndUserIdWithDetails(4L, "serhii"))
                .thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> reservationService.cancelReservation("serhii", 4L))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Past reservations cannot be cancelled.");

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.ACTIVE);
        assertThat(reservation.getCancelledAt()).isNull();
    }

    private Reservation createReservation() {
        return createReservation(LocalDate.now().plusDays(7));
    }

    private Reservation createReservation(LocalDate bookingDate) {
        Desk desk = createDesk();
        Reservation reservation = new Reservation(
                desk,
                "serhii",
                bookingDate
        );

        ReflectionTestUtils.setField(reservation, "id", 4L);

        return reservation;
    }

    private Desk createDesk() {
        Location location = new Location(
                "Hannover Mitte",
                "Hannover",
                "Königstraße 1, 30175 Hannover"
        );
        ReflectionTestUtils.setField(location, "id", 1L);

        Desk desk = new Desk(
                location,
                "HM-001",
                1,
                "Open Space A",
                Set.of(DeskFeature.DUAL_MONITOR, DeskFeature.HEIGHT_ADJUSTABLE)
        );
        ReflectionTestUtils.setField(desk, "id", 1L);

        return desk;
    }
}