package io.github.infinityinside.roombooking.booking;

import io.github.infinityinside.roombooking.api.model.*;
import io.github.infinityinside.roombooking.user.AppUser;
import org.springframework.data.domain.Page;

final class BookingMapper {

    private BookingMapper() {
    }

    /** The booking's room must be loaded. */
    static BookingDto toDto(Booking booking) {
        return new BookingDto()
                .id(booking.getId())
                .room(new RoomSummaryDto().id(booking.getRoom().getId()).name(booking.getRoom().getName()))
                .title(booking.getTitle())
                .description(booking.getDescription())
                .start(booking.getStartTime())
                .end(booking.getEndTime())
                .status(BookingStatusDto.valueOf(booking.getStatus().name()))
                .createdAt(booking.getCreatedAt());
    }

    static BookingPageDto toPageDto(Page<Booking> page) {
        return new BookingPageDto()
                .page(page.getNumber() + 1)
                .size(page.getSize())
                .totalItems(Math.toIntExact(page.getTotalElements()))
                .totalPages(page.getTotalPages())
                .items(page.getContent().stream().map(BookingMapper::toDto).toList());
    }

    /** The booking's room and user must be loaded. */
    static AdminBookingDto toAdminDto(Booking booking) {
        AppUser user = booking.getUser();
        return new AdminBookingDto()
                .id(booking.getId())
                .room(new RoomSummaryDto().id(booking.getRoom().getId()).name(booking.getRoom().getName()))
                .title(booking.getTitle())
                .description(booking.getDescription())
                .start(booking.getStartTime())
                .end(booking.getEndTime())
                .status(BookingStatusDto.valueOf(booking.getStatus().name()))
                .createdAt(booking.getCreatedAt())
                .user(new UserSummaryDto()
                        .id(user.getId())
                        .firstName(user.getFirstName())
                        .lastName(user.getLastName())
                        .email(user.getEmail()));
    }

    static AdminBookingPageDto toAdminPageDto(Page<Booking> page) {
        return new AdminBookingPageDto()
                .page(page.getNumber() + 1)
                .size(page.getSize())
                .totalItems(Math.toIntExact(page.getTotalElements()))
                .totalPages(page.getTotalPages())
                .items(page.getContent().stream().map(BookingMapper::toAdminDto).toList());
    }
}