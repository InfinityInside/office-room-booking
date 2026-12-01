package io.github.infinityinside.roombooking.room;

import io.github.infinityinside.roombooking.api.model.AdminRoomDto;
import io.github.infinityinside.roombooking.api.model.RoomDto;
import io.github.infinityinside.roombooking.equipment.EquipmentType;
import io.github.infinityinside.roombooking.grant.AccessGrant;
import java.util.List;

final class RoomMapper {

    private RoomMapper() {
    }

    /** The room's equipment and grants must already be loaded. */
    static RoomDto toDto(Room room) {
        return new RoomDto()
                .id(room.getId())
                .name(room.getName())
                .floor(room.getFloor())
                .capacity(room.getCapacity())
                .description(room.getDescription())
                .equipmentIds(equipmentIds(room))
                .restricted(room.isRestricted());
    }

    static AdminRoomDto toAdminDto(Room room) {
        return new AdminRoomDto()
                .id(room.getId())
                .name(room.getName())
                .floor(room.getFloor())
                .capacity(room.getCapacity())
                .description(room.getDescription())
                .equipmentIds(equipmentIds(room))
                .restricted(room.isRestricted())
                .active(room.isActive())
                .grantIds(room.getRequiredGrants().stream().map(AccessGrant::getId).sorted().toList());
    }

    private static List<Long> equipmentIds(Room room) {
        return room.getEquipment().stream().map(EquipmentType::getId).sorted().toList();
    }
}