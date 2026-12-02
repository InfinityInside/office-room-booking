package io.github.infinityinside.roombooking.booking.rules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.infinityinside.roombooking.IntegrationTest;
import io.github.infinityinside.roombooking.security.TestUsers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class BookingRulesTests {

    @Autowired private MockMvcTester mvc;
    @Autowired private TestUsers testUsers;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void servesTheRulesWithTheOfficeTimeZone() {
        assertThat(mvc.get().uri("/api/booking-rules").header(HttpHeaders.AUTHORIZATION, testUsers.bearerForNewUser()))
                .hasStatusOk()
                .bodyJson()
                .isStrictlyEqualTo("""
                        {
                            "openTime": "07:00",
                            "closeTime": "20:00",
                            "stepMinutes": 15,
                            "minMinutes": 15,
                            "maxMinutes": 240,
                            "maxDaysAhead": 30,
                            "timeZone": "Europe/Warsaw"
                        }
                        """);
    }

    @Test
    void requiresAuthentication() {
        assertThat(mvc.get().uri("/api/booking-rules")).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void theTableHoldsExactlyOneRow() {
        assertThatThrownBy(() -> jdbc.update("""
                insert into booking_rules (id, open_time, close_time, step_minutes, min_minutes, max_minutes, max_days_ahead)
                values (2, '07:00', '20:00', 15, 15, 240, 30)
                """))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("booking_rules_single_row");
    }
}