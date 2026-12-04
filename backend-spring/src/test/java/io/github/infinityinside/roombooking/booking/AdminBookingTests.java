package io.github.infinityinside.roombooking.booking;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.infinityinside.roombooking.IntegrationTest;
import io.github.infinityinside.roombooking.room.Room;
import io.github.infinityinside.roombooking.room.RoomRepository;
import io.github.infinityinside.roombooking.security.TestUsers;
import io.github.infinityinside.roombooking.user.AppUser;
import io.github.infinityinside.roombooking.user.AppUserRepository;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MockMvcTester.MockMvcRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** Office zone: Europe/Warsaw, UTC+1 in January. */
@IntegrationTest
@Transactional
class AdminBookingsTests {

    private static final Instant CREATED = Instant.parse("2030-01-01T12:00:00Z");

    @Autowired private MockMvcTester mvc;
    @Autowired private TestUsers testUsers;
    @Autowired private AppUserRepository users;
    @Autowired private RoomRepository rooms;
    @Autowired private BookingRepository bookings;

    private String adminToken;
    private Room aurora;

    @BeforeEach
    void createBookings() {
        adminToken = testUsers.bearerForNewAdmin();
        AppUser tom = users.save(new AppUser("Tom", "Novak", "tom@office.test", "unused", CREATED));
        AppUser ivy = users.save(new AppUser("Ivy", "Tech", "ivy@office.test", "unused", CREATED));
        aurora = rooms.save(new Room("Aurora", 1, 6, ""));
        Room cosmos = rooms.save(new Room("Cosmos", 2, 4, ""));

        book(aurora, tom, "Standup", "2030-01-09T23:30:00Z");          // 00:30 on the 10th in Warsaw
        book(aurora, ivy, "Sprint review", "2030-01-10T12:00:00Z");
        book(cosmos, ivy, "50% budget talk", "2030-01-11T09:00:00Z");
        Booking cancelled = book(cosmos, tom, "Cancelled sync", "2030-01-12T09:00:00Z");
        cancelled.cancel(CREATED);
    }

    @Test
    void listsEveryoneNewestFirstWithTheBooker() {
        assertThat(list(""))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        { "page": 1, "totalItems": 4,
                          "items": [ { "title": "Cancelled sync", "status": "CANCELLED",
                                       "user": { "firstName": "Tom", "email": "tom@office.test" } },
                                     { "title": "50% budget talk" }, { "title": "Sprint review" }, { "title": "Standup" } ] }
                        """);
    }

    @Test
    void dateMeansADayInTheOfficeTimeZone() {
        assertTitles(list("?date=2030-01-10"), "Sprint review", "Standup");
    }

    @Test
    void filtersByRoomAndStatus() {
        assertTitles(list("?roomId=" + aurora.getId()), "Sprint review", "Standup");
        assertTitles(list("?status=CANCELLED"), "Cancelled sync");
    }

    @Test
    void searchesTitlesNamesAndEmailsIgnoringCase() {
        assertTitles(list("?q=SPRINT"), "Sprint review");
        assertTitles(list("?q=tom novak"), "Cancelled sync", "Standup");
        assertTitles(list("?q=ivy@office"), "50% budget talk", "Sprint review");
    }

    @Test
    void wildcardCharactersInTheSearchAreLiteral() {
        assertTitles(list("?q=50%"), "50% budget talk");
        assertTitles(list("?q=_"));
    }

    @Test
    void regularUsersGet403() {
        assertThat(mvc.get().uri("/api/admin/bookings").header(HttpHeaders.AUTHORIZATION, testUsers.bearerForNewUser()))
                .hasStatus(HttpStatus.FORBIDDEN);
    }

    // Helpers

    private Booking book(Room room, AppUser user, String title, String start) {
        Instant from = Instant.parse(start);
        return bookings.save(new Booking(room, user, title, "", from, from.plusSeconds(3_600), CREATED));
    }

    private MockMvcRequestBuilder list(String query) {
        return mvc.get().uri("/api/admin/bookings" + query).header(HttpHeaders.AUTHORIZATION, adminToken);
    }

    private static void assertTitles(MockMvcRequestBuilder request, String... titles) {
        assertThat(request)
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.items[*].title")
                .asArray()
                .containsExactly(titles);
    }
}