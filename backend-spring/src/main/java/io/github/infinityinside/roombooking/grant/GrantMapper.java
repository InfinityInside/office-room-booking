package io.github.infinityinside.roombooking.grant;

import io.github.infinityinside.roombooking.api.model.AdminGrantDto;
import io.github.infinityinside.roombooking.api.model.GrantDto;
import io.github.infinityinside.roombooking.api.model.GrantTypeDto;
import io.github.infinityinside.roombooking.api.model.RoomSummaryDto;
import io.github.infinityinside.roombooking.grant.GrantService.GrantOverview;

final class GrantMapper {

    private GrantMapper() {
    }

    static GrantDto toDto(AccessGrant grant) {
        return new GrantDto()
                .id(grant.getId())
                .code(grant.getCode())
                .name(grant.getName())
                .type(GrantTypeDto.valueOf(grant.getType().name()))
                .description(grant.getDescription())
                .active(grant.isActive());
    }

    static AdminGrantDto toAdminDto(GrantOverview overview) {
        AccessGrant grant = overview.grant();
        return new AdminGrantDto()
                .id(grant.getId())
                .code(grant.getCode())
                .name(grant.getName())
                .type(GrantTypeDto.valueOf(grant.getType().name()))
                .description(grant.getDescription())
                .active(grant.isActive())
                .userCount(Math.toIntExact(overview.userCount()))
                .rooms(overview.rooms().stream()
                        .map(room -> new RoomSummaryDto().id(room.id()).name(room.name()))
                        .toList());
    }
}