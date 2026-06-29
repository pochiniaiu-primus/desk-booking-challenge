package com.serhiihonchar.deskbooking.desk;

import com.serhiihonchar.deskbooking.common.dto.PageResponse;
import com.serhiihonchar.deskbooking.common.exception.ResourceNotFoundException;
import com.serhiihonchar.deskbooking.desk.dto.DeskResponse;
import com.serhiihonchar.deskbooking.location.Location;
import com.serhiihonchar.deskbooking.reservation.ReservationStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeskServiceTest {

    private static final LocalDate BOOKING_DATE = LocalDate.now().plusDays(7);

    @Mock
    private DeskRepository deskRepository;

    @InjectMocks
    private DeskService deskService;

    @Test
    void searchAvailableDesks_usesQueryWithoutFeatureFilter_whenNoFeaturesRequested() {
        Page<Desk> deskPage = singleDeskPage();

        when(deskRepository.searchAvailableDesks(
                eq(BOOKING_DATE),
                eq(1L),
                eq(ReservationStatus.ACTIVE),
                any(Pageable.class)
        )).thenReturn(deskPage);

        PageResponse<DeskResponse> response = deskService.searchAvailableDesks(
                BOOKING_DATE,
                1L,
                Set.of(),
                0,
                20
        );

        assertThat(response.content()).hasSize(1);
        assertThat(response.content().get(0).code()).isEqualTo("HM-001");
        assertThat(response.totalElements()).isEqualTo(1);

        // When no features are requested, the simpler query should be used.
        // This avoids passing an empty IN-clause to JPQL.
        verify(deskRepository).searchAvailableDesks(
                eq(BOOKING_DATE),
                eq(1L),
                eq(ReservationStatus.ACTIVE),
                any(Pageable.class)
        );

        verify(deskRepository, never()).searchAvailableDesksWithFeatures(
                any(),
                any(),
                any(),
                any(),
                anyLong(),
                any()
        );
    }

    @Test
    void searchAvailableDesks_usesQueryWithFeatureFilter_whenFeaturesRequested() {
        Page<Desk> deskPage = singleDeskPage();
        Set<DeskFeature> features = Set.of(
                DeskFeature.DUAL_MONITOR,
                DeskFeature.QUIET_AREA
        );

        when(deskRepository.searchAvailableDesksWithFeatures(
                eq(BOOKING_DATE),
                eq(1L),
                eq(ReservationStatus.ACTIVE),
                eq(features),
                eq(2L),
                any(Pageable.class)
        )).thenReturn(deskPage);

        PageResponse<DeskResponse> response = deskService.searchAvailableDesks(
                BOOKING_DATE,
                1L,
                features,
                0,
                20
        );

        assertThat(response.content()).hasSize(1);

        // featureCount must match the number of requested features.
        // The repository query uses this value to enforce AND semantics:
        // a desk must contain all requested features, not just one of them.
        ArgumentCaptor<Long> featureCountCaptor = ArgumentCaptor.forClass(Long.class);

        verify(deskRepository).searchAvailableDesksWithFeatures(
                eq(BOOKING_DATE),
                eq(1L),
                eq(ReservationStatus.ACTIVE),
                eq(features),
                featureCountCaptor.capture(),
                any(Pageable.class)
        );

        assertThat(featureCountCaptor.getValue()).isEqualTo(2L);

        verify(deskRepository, never()).searchAvailableDesks(
                any(),
                any(),
                any(),
                any()
        );
    }

    @Test
    void searchAvailableDesks_treatsNullFeaturesAsNoFilter() {
        Page<Desk> deskPage = singleDeskPage();

        when(deskRepository.searchAvailableDesks(
                eq(BOOKING_DATE),
                eq(null),
                eq(ReservationStatus.ACTIVE),
                any(Pageable.class)
        )).thenReturn(deskPage);

        PageResponse<DeskResponse> response = deskService.searchAvailableDesks(
                BOOKING_DATE,
                null,
                null,
                0,
                20
        );

        assertThat(response.content()).hasSize(1);

        verify(deskRepository).searchAvailableDesks(
                eq(BOOKING_DATE),
                eq(null),
                eq(ReservationStatus.ACTIVE),
                any(Pageable.class)
        );

        verify(deskRepository, never()).searchAvailableDesksWithFeatures(
                any(),
                any(),
                any(),
                any(),
                anyLong(),
                any()
        );
    }

    @Test
    void searchAvailableDesks_mapsPaginationMetadataIntoResponse() {
        Desk desk = createDesk();
        Page<Desk> deskPage = new PageImpl<>(
                List.of(desk),
                Pageable.ofSize(5),
                12
        );

        when(deskRepository.searchAvailableDesks(
                eq(BOOKING_DATE),
                eq(null),
                eq(ReservationStatus.ACTIVE),
                any(Pageable.class)
        )).thenReturn(deskPage);

        PageResponse<DeskResponse> response = deskService.searchAvailableDesks(
                BOOKING_DATE,
                null,
                Set.of(),
                0,
                5
        );

        assertThat(response.page()).isZero();
        assertThat(response.size()).isEqualTo(5);
        assertThat(response.totalElements()).isEqualTo(12);
        assertThat(response.totalPages()).isEqualTo(3);
        assertThat(response.first()).isTrue();
        assertThat(response.last()).isFalse();
    }

    @Test
    void searchAvailableDesks_usesStableSortingByDeskCode() {
        Page<Desk> deskPage = singleDeskPage();

        when(deskRepository.searchAvailableDesks(
                eq(BOOKING_DATE),
                eq(null),
                eq(ReservationStatus.ACTIVE),
                any(Pageable.class)
        )).thenReturn(deskPage);

        deskService.searchAvailableDesks(
                BOOKING_DATE,
                null,
                Set.of(),
                0,
                20
        );

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);

        verify(deskRepository).searchAvailableDesks(
                eq(BOOKING_DATE),
                eq(null),
                eq(ReservationStatus.ACTIVE),
                pageableCaptor.capture()
        );

        Pageable pageable = pageableCaptor.getValue();
        Sort.Order codeOrder = pageable.getSort().getOrderFor("code");

        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(20);
        assertThat(codeOrder).isNotNull();
        assertThat(codeOrder.getDirection()).isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void getDeskById_returnsDeskResponse_whenDeskExists() {
        Desk desk = createDesk();

        when(deskRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(desk));

        DeskResponse response = deskService.getDeskById(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.code()).isEqualTo("HM-001");
        assertThat(response.floorNumber()).isEqualTo(1);
        assertThat(response.area()).isEqualTo("Open Space A");
        assertThat(response.active()).isTrue();
        assertThat(response.location().name()).isEqualTo("Hannover Mitte");

        // Features are sorted by enum name inside DeskResponse.from(...).
        // This keeps the API response deterministic.
        assertThat(response.features())
                .containsExactly(
                        DeskFeature.DUAL_MONITOR,
                        DeskFeature.HEIGHT_ADJUSTABLE
                );
    }

    @Test
    void getDeskById_throwsNotFound_whenDeskDoesNotExist() {
        when(deskRepository.findByIdWithDetails(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> deskService.getDeskById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Desk with id 999 was not found.");
    }

    private Page<Desk> singleDeskPage() {
        return new PageImpl<>(
                List.of(createDesk()),
                Pageable.ofSize(20),
                1
        );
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