package io.github.infinityinside.roombooking.booking;

import io.github.infinityinside.roombooking.api.model.BookingDto;
import io.github.infinityinside.roombooking.api.model.BookingPageDto;
import io.github.infinityinside.roombooking.api.model.BookingStatusDto;
import io.github.infinityinside.roombooking.api.model.RoomSummaryDto;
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
}