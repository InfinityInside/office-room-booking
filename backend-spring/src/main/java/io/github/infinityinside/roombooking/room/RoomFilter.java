package io.github.infinityinside.roombooking.room;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.domain.Specification;

/** The optional filters of GET /rooms. Missing values mean "no restriction". */
public record RoomFilter(
        @Nullable Integer minCapacity,
        @Nullable Integer floor,
        @Nullable List<Long> equipmentIds) {

    Specification<Room> toSpecification() {
        List<Specification<Room>> conditions = new ArrayList<>();
        if (minCapacity != null) {
            conditions.add(RoomSpecifications.capacityAtLeast(minCapacity));
        }
        if (floor != null) {
            conditions.add(RoomSpecifications.onFloor(floor));
        }
        if (equipmentIds != null && !equipmentIds.isEmpty()) {
            conditions.add(RoomSpecifications.hasAllEquipment(new HashSet<>(equipmentIds)));
        }
        return Specification.allOf(conditions);
    }
}