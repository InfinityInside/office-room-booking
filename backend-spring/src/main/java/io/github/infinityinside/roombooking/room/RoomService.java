package io.github.infinityinside.roombooking.room;

import io.github.infinityinside.roombooking.config.OfficeProperties;
import io.github.infinityinside.roombooking.error.InvalidInputException;
import io.github.infinityinside.roombooking.error.NotFoundException;
import io.github.infinityinside.roombooking.security.AuthenticatedUser;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class RoomService {

    private static final Sort BY_FLOOR_AND_NAME = Sort.by("floor", "name");

    private final RoomRepository rooms;
    private final AuthenticatedUser currentUser;
    private final OfficeProperties office;
    private final RoomTimelineQuery timelineQuery;

    public RoomService(RoomRepository rooms, AuthenticatedUser currentUser, OfficeProperties office, RoomTimelineQuery timelineQuery) {
        this.rooms = rooms;
        this.currentUser = currentUser;
        this.office = office;
        this.timelineQuery = timelineQuery;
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

    public record TimelineSlot(long id, Instant start, Instant end, boolean own, String title) {
    }

    /** A room's confirmed bookings on one calendar day in the office's time zone. Titles only on the user's own. */
    @Transactional(readOnly = true)
    public List<TimelineSlot> timeline(long roomId, LocalDate date) {
        getBookable(roomId);   // 404 unless the user may book the room

        ZoneId zone = office.timeZone();
        Instant dayStart = date.atStartOfDay(zone).toInstant();
        Instant nextDayStart = date.plusDays(1).atStartOfDay(zone).toInstant();
        long me = currentUser.id();

        return timelineQuery.findConfirmed(roomId, dayStart, nextDayStart).stream()
                .map(row -> {
                    boolean own = row.userId() == me;
                    return new TimelineSlot(row.id(), row.start(), row.end(), own, own ? row.title() : null);
                })
                .toList();
    }
}