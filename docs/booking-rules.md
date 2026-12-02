# Booking rules

Every backend enforces the same rules. Their values live in the one-row `booking_rules` table
(see `database/migrations/V2__create_booking_rules.sql`), and the office's time zone comes from
the `OFFICE_TIME_ZONE` environment variable (IANA name, e.g. `Europe/Warsaw`).
`GET /booking-rules` returns both, so the frontend can offer only valid choices.

All times below are in the office's time zone. "Now" is the server's current time.

| # | Rule | Violation |
|---|------|-----------|
| 1 | The room is active and the user may book it (unrestricted, restricted to one of the user's active grants, or the user is an admin). | 404 |
| 2 | `end` is after `start`. | 422 on `end` |
| 3 | `start` is after now. | 422 on `start` |
| 4 | `start` is on a date at most `max_days_ahead` days after today. | 422 on `start` |
| 5 | `start` and `end` are on the grid: whole minutes, a multiple of `step_minutes` after midnight. | 422 on the field |
| 6 | The length is between `min_minutes` and `max_minutes`, inclusive. | 422 on `end` |
| 7 | `start` is at or after `open_time`, `end` at or before `close_time`, on the same date. | 422 on the field |
| 8 | No confirmed booking of the same room overlaps `[start, end)`. Enforced by the `booking_no_overlap` constraint. | 409 |

Titles are trimmed before saving; a title that is blank after trimming is rejected by the contract (422).

## Day boundaries

"A day" (for the room timeline and the admin date filter) runs from the start of that date
to the start of the next one in the office's time zone. It is not always 24 hours,
because of daylight saving time.