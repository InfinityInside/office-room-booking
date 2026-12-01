package io.github.infinityinside.roombooking.room;

import io.github.infinityinside.roombooking.error.InvalidInputException;
import io.github.infinityinside.roombooking.error.NotFoundException;
import io.github.infinityinside.roombooking.security.AuthenticatedUser;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class RoomService {

    private static final Sort BY_FLOOR_AND_NAME = Sort.by("floor", "name");

    private final RoomRepository rooms;
    private final AuthenticatedUser currentUser;

    public RoomService(RoomRepository rooms, AuthenticatedUser currentUser) {
        this.rooms = rooms;
        this.currentUser = currentUser;
    }

    /** Rooms the current user may book, matching the filter. */
    @Transactional(readOnly = true)
    public List<Room> findBookable(RoomFilter filter) {
        return rooms.findAll(bookableByCurrentUser().and(filter.toSpecification()), BY_FLOOR_AND_NAME);
    }

    /** One room, if the current user may book it. Otherwise, 404, so restricted rooms aren't revealed. */
    @Transactional(readOnly = true)
    public Room getBookable(long id) {
        return rooms.findOne(bookableByCurrentUser().and(RoomSpecifications.hasId(id)))
                .orElseThrow(() -> NotFoundException.of("Room", id));
    }

    /** Every room, including inactive ones. Admin endpoints only. */
    @Transactional(readOnly = true)
    public List<Room> findAll() {
        return rooms.findAllByOrderByFloorAscNameAsc();
    }

    private Specification<Room> bookableByCurrentUser() {
        return RoomSpecifications.bookableBy(currentUser.grantCodes(), currentUser.isAdmin());
    }

    public record RoomAvailability(Room room, boolean available) {
    }

    /** The rooms of findBookable, each marked available if no confirmed booking overlaps [start, end). */
    @Transactional(readOnly = true)
    public List<RoomAvailability> searchAvailability(Instant start, Instant end, RoomFilter filter) {
        if (!end.isAfter(start)) {
            throw new InvalidInputException("end", "Must be after start.");
        }
        List<Room> candidates = findBookable(filter);
        if (candidates.isEmpty()) {
            return List.of();
        }
        List<Long> ids = candidates.stream().map(Room::getId).toList();
        Set<Long> booked = new HashSet<>(rooms.findRoomIdsBookedBetween(ids, start, end));
        return candidates.stream()
                .map(room -> new RoomAvailability(room, !booked.contains(room.getId())))
                .toList();
    }
}