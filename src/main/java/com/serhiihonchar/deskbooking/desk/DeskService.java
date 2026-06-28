package com.serhiihonchar.deskbooking.desk;

import com.serhiihonchar.deskbooking.common.dto.PageResponse;
import com.serhiihonchar.deskbooking.desk.dto.DeskResponse;
import com.serhiihonchar.deskbooking.reservation.ReservationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.serhiihonchar.deskbooking.common.exception.ResourceNotFoundException;

import java.time.LocalDate;
import java.util.Set;


@Service
public class DeskService {

    private final DeskRepository deskRepository;

    public DeskService(DeskRepository deskRepository) {
        this.deskRepository = deskRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<DeskResponse> searchAvailableDesks(
            LocalDate date,
            Long locationId,
            Set<DeskFeature> requestedFeatures,
            int page,
            int size
    ) {
        Set<DeskFeature> normalizedFeatures = normalizeFeatures(requestedFeatures);

        PageRequest pageRequest = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.ASC, "code")
        );

        Page<Desk> desks = normalizedFeatures.isEmpty()
                ? searchWithoutFeatureFilter(date, locationId, pageRequest)
                : searchWithFeatureFilter(date, locationId, normalizedFeatures, pageRequest);

        Page<DeskResponse> responsePage = desks.map(DeskResponse::from);

        return PageResponse.from(responsePage);
    }

    @Transactional(readOnly = true)
    public DeskResponse getDeskById(Long id) {
        return deskRepository.findByIdWithDetails(id)
                .map(DeskResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Desk", id));
    }

    private Page<Desk> searchWithoutFeatureFilter(
            LocalDate date,
            Long locationId,
            PageRequest pageRequest
    ) {
        return deskRepository.searchAvailableDesks(
                date,
                locationId,
                ReservationStatus.ACTIVE,
                pageRequest
        );
    }

    private Page<Desk> searchWithFeatureFilter(
            LocalDate date,
            Long locationId,
            Set<DeskFeature> features,
            PageRequest pageRequest
    ) {
        return deskRepository.searchAvailableDesksWithFeatures(
                date,
                locationId,
                ReservationStatus.ACTIVE,
                features,
                features.size(),
                pageRequest
        );
    }

    private Set<DeskFeature> normalizeFeatures(Set<DeskFeature> requestedFeatures) {
        if (requestedFeatures == null || requestedFeatures.isEmpty()) {
            return Set.of();
        }

        return Set.copyOf(requestedFeatures);
    }
}