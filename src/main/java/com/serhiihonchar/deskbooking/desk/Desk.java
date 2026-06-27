package com.serhiihonchar.deskbooking.desk;

import com.serhiihonchar.deskbooking.location.Location;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "desks")
public class Desk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "location_id", nullable = false)
    private Location location;

    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    @Column(name = "floor_number", nullable = false)
    private Integer floorNumber;

    @Column(name = "area", nullable = false, length = 100)
    private String area;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "desk_features",
            joinColumns = @JoinColumn(name = "desk_id")
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "feature", nullable = false, length = 50)
    private Set<DeskFeature> features = new HashSet<>();

    protected Desk() {
        // Required by JPA.
    }

    public Desk(Location location, String code, Integer floorNumber, String area, Set<DeskFeature> features) {
        this.location = location;
        this.code = code;
        this.floorNumber = floorNumber;
        this.area = area;
        this.features = features == null ? new HashSet<>() : new HashSet<>(features);
        this.active = true;
    }

    public Long getId() {
        return id;
    }

    public Location getLocation() {
        return location;
    }

    public String getCode() {
        return code;
    }

    public Integer getFloorNumber() {
        return floorNumber;
    }

    public String getArea() {
        return area;
    }

    public boolean isActive() {
        return active;
    }

    public Set<DeskFeature> getFeatures() {
        return Set.copyOf(features);
    }

    public void setLocation(Location location) {
        this.location = location;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public void setFloorNumber(Integer floorNumber) {
        this.floorNumber = floorNumber;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public void replaceFeatures(Set<DeskFeature> features) {
        this.features.clear();

        if (features != null) {
            this.features.addAll(features);
        }
    }

    public void addFeature(DeskFeature feature) {
        this.features.add(feature);
    }

    public void removeFeature(DeskFeature feature) {
        this.features.remove(feature);
    }
}