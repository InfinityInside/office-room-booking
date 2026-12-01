package io.github.infinityinside.roombooking.room;

import io.github.infinityinside.roombooking.api.RoomsApi;
import io.github.infinityinside.roombooking.api.model.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
class RoomController implements RoomsApi {

    private final RoomService rooms;

    RoomController(RoomService rooms) {
        this.rooms = rooms;
    }

    @Override
    public ResponseEntity<List<RoomDto>> listRooms(Integer minCapacity, Integer floor, List<Long> equipmentId) {
        List<Room> found = rooms.findBookable(new RoomFilter(minCapacity, floor, equipmentId));
        return ResponseEntity.ok(found.stream().map(RoomMapper::toDto).toList());
    }

    @Override
    public ResponseEntity<RoomDto> getRoom(Long roomId) {
        return ResponseEntity.ok(RoomMapper.toDto(rooms.getBookable(roomId)));
    }

    @Override
    public ResponseEntity<List<AdminRoomDto>> listAllRooms() {
        return ResponseEntity.ok(rooms.findAll().stream().map(RoomMapper::toAdminDto).toList());
    }


    @Override
    public ResponseEntity<AdminRoomDto> createRoom(RoomInputDto input) {
        Room created = rooms.create(toDetails(input));
        return ResponseEntity.status(HttpStatus.CREATED).body(RoomMapper.toAdminDto(created));
    }

    @Override
    public ResponseEntity<List<RoomBookingSlotDto>> listRoomBookings(Long roomId, LocalDate date) {
        List<RoomBookingSlotDto> body = rooms.timeline(roomId, date).stream()
                .map(slot -> new RoomBookingSlotDto()
                        .id(slot.id())
                        .start(slot.start())
                        .end(slot.end())
                        .own(slot.own())
                        .title(slot.title()))
                .toList();
        return ResponseEntity.ok(body);
    }

    @Override
    public ResponseEntity<List<RoomAvailabilityDto>> searchRoomAvailability(
            Instant start, Instant end, Integer minCapacity, Integer floor, List<Long> equipmentId) {
        List<RoomAvailabilityDto> body = rooms.searchAvailability(start, end, new RoomFilter(minCapacity, floor, equipmentId))
                .stream()
                .map(result -> new RoomAvailabilityDto()
                        .room(RoomMapper.toDto(result.room()))
                        .available(result.available()))
                .toList();
        return ResponseEntity.ok(body);
    }

    @Override
    public ResponseEntity<AdminRoomDto> updateRoom(Long roomId, RoomInputDto input) {
        return ResponseEntity.ok(RoomMapper.toAdminDto(rooms.update(roomId, toDetails(input))));
    }

    private static RoomService.RoomDetails toDetails(RoomInputDto input) {
        return new RoomService.RoomDetails(
                input.getName(), input.getFloor(), input.getCapacity(), input.getDescription(),
                input.getActive(), input.getEquipmentIds(), input.getGrantIds());
    }
}