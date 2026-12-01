package io.github.infinityinside.roombooking.room;

import io.github.infinityinside.roombooking.equipment.EquipmentType;
import io.github.infinityinside.roombooking.grant.AccessGrant;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.Collection;
import java.util.Set;
import org.springframework.data.jpa.domain.Specification;

/** The building blocks of room queries. */
final class RoomSpecifications {

    private RoomSpecifications() {
    }

    static Specification<Room> hasId(long id) {
        return (room, query, cb) -> cb.equal(room.get("id"), id);
    }

    static Specification<Room> isActive() {
        return (room, query, cb) -> cb.isTrue(room.get("active"));
    }

    static Specification<Room> capacityAtLeast(int minCapacity) {
        return (room, query, cb) -> cb.greaterThanOrEqualTo(room.get("capacity"), minCapacity);
    }

    static Specification<Room> onFloor(int floor) {
        return (room, query, cb) -> cb.equal(room.get("floor"), floor);
    }

    /** The room has every one of these equipment types. */
    static Specification<Room> hasAllEquipment(Set<Long> equipmentIds) {
        return (room, query, cb) -> {
            Subquery<Long> matching = query.subquery(Long.class);
            Root<Room> sameRoom = matching.from(Room.class);
            Join<Room, EquipmentType> equipment = sameRoom.join("equipment");
            matching.select(cb.countDistinct(equipment.get("id")))
                    .where(cb.equal(sameRoom, room), equipment.get("id").in(equipmentIds));
            return cb.equal(matching, (long) equipmentIds.size());
        };
    }

    /** The room is unrestricted, or restricted to one of these grants. */
    static Specification<Room> openToAnyOf(Collection<String> grantCodes) {
        return (room, query, cb) -> {
            Subquery<Long> anyRequirement = query.subquery(Long.class);
            Root<Room> sameRoom = anyRequirement.from(Room.class);
            anyRequirement.select(sameRoom.join("requiredGrants").get("id"))
                    .where(cb.equal(sameRoom, room));
            var unrestricted = cb.not(cb.exists(anyRequirement));
            if (grantCodes.isEmpty()) {
                return unrestricted;
            }

            Subquery<Long> heldRequirement = query.subquery(Long.class);
            Root<Room> sameRoomAgain = heldRequirement.from(Room.class);
            Join<Room, AccessGrant> required = sameRoomAgain.join("requiredGrants");
            heldRequirement.select(required.get("id"))
                    .where(cb.equal(sameRoomAgain, room), required.get("code").in(grantCodes));
            return cb.or(unrestricted, cb.exists(heldRequirement));
        };
    }

    /** What the current user may see and book: active rooms, filtered by access unless they're an admin. */
    static Specification<Room> bookableBy(Collection<String> grantCodes, boolean isAdmin) {
        return isAdmin ? isActive() : isActive().and(openToAnyOf(grantCodes));
    }
}