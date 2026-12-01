package io.github.infinityinside.roombooking.room;

import io.github.infinityinside.roombooking.config.OfficeProperties;
import io.github.infinityinside.roombooking.equipment.EquipmentType;
import io.github.infinityinside.roombooking.equipment.EquipmentTypeRepository;
import io.github.infinityinside.roombooking.error.ConflictException;
import io.github.infinityinside.roombooking.error.InvalidInputException;
import io.github.infinityinside.roombooking.error.NotFoundException;
import io.github.infinityinside.roombooking.grant.AccessGrant;
import io.github.infinityinside.roombooking.grant.AccessGrantRepository;
import io.github.infinityinside.roombooking.grant.GrantType;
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
    private final EquipmentTypeRepository equipmentTypes;
    private final AccessGrantRepository grants;

    public RoomService(RoomRepository rooms, AuthenticatedUser currentUser, OfficeProperties office, RoomTimelineQuery timelineQuery, EquipmentTypeRepository equipmentTypes, AccessGrantRepository grants) {
        this.rooms = rooms;
        this.currentUser = currentUser;
        this.office = office;
        this.timelineQuery = timelineQuery;
        this.equipmentTypes = equipmentTypes;
        this.grants = grants;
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

    /** A room's editable details, as the admin form sends them. */
    public record RoomDetails(
            String name, int floor, int capacity, String description, boolean active,
            List<Long> equipmentIds, List<Long> grantIds) {
    }

    @Transactional
    public Room create(RoomDetails details) {
        String name = details.name().strip();
        if (rooms.existsByNameIgnoringCase(name)) {
            throw new ConflictException("A room named %s already exists.".formatted(name));
        }
        Room room = new Room(name, details.floor(), details.capacity(), details.description());
        applyDetails(room, name, details);
        return rooms.save(room);
    }

    @Transactional
    public Room update(long id, RoomDetails details) {
        Room room = rooms.findOne(RoomSpecifications.hasId(id))
                .orElseThrow(() -> NotFoundException.of("Room", id));
        String name = details.name().strip();
        if (rooms.existsByNameIgnoringCaseExcept(name, id)) {
            throw new ConflictException("A room named %s already exists.".formatted(name));
        }
        applyDetails(room, name, details);
        rooms.flush();
        return room;
    }

    private void applyDetails(Room room, String name, RoomDetails details) {
        room.update(name, details.floor(), details.capacity(), details.description(), details.active(),
                loadEquipment(details.equipmentIds()), loadRoomAccessGrants(details.grantIds()));
    }

    private Set<EquipmentType> loadEquipment(List<Long> ids) {
        Set<Long> wanted = new HashSet<>(ids);
        List<EquipmentType> found = equipmentTypes.findAllById(wanted);
        if (found.size() != wanted.size()) {
            throw new InvalidInputException("equipmentIds", "Unknown equipment type ids: %s."
                    .formatted(missingIds(wanted, found.stream().map(EquipmentType::getId).toList())));
        }
        return new HashSet<>(found);
    }

    private Set<AccessGrant> loadRoomAccessGrants(List<Long> ids) {
        Set<Long> wanted = new HashSet<>(ids);
        List<AccessGrant> found = grants.findAllById(wanted);
        if (found.size() != wanted.size()) {
            throw new InvalidInputException("grantIds", "Unknown grant ids: %s."
                    .formatted(missingIds(wanted, found.stream().map(AccessGrant::getId).toList())));
        }
        if (found.stream().anyMatch(grant -> grant.getType() != GrantType.ROOM_ACCESS)) {
            throw new InvalidInputException("grantIds", "Only room-access grants can restrict a room.");
        }
        return new HashSet<>(found);
    }

    private static List<Long> missingIds(Set<Long> wanted, List<Long> found) {
        return wanted.stream().filter(id -> !found.contains(id)).sorted().toList();
    }
}