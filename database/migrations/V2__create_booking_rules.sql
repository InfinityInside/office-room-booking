-- The rules every booking must follow. Exactly one row; every backend reads it.
-- Times are in the office's time zone (OFFICE_TIME_ZONE).
CREATE TABLE booking_rules (
                               id             integer PRIMARY KEY DEFAULT 1,
                               open_time      time    NOT NULL,
                               close_time     time    NOT NULL,
                               step_minutes   integer NOT NULL,
                               min_minutes    integer NOT NULL,
                               max_minutes    integer NOT NULL,
                               max_days_ahead integer NOT NULL,

                               CONSTRAINT booking_rules_single_row CHECK (id = 1),
                               CONSTRAINT booking_rules_open_before_close CHECK (open_time < close_time),
                               CONSTRAINT booking_rules_step_divides_hour CHECK (step_minutes BETWEEN 1 AND 60 AND 60 % step_minutes = 0),
    CONSTRAINT booking_rules_lengths CHECK (min_minutes >= step_minutes AND max_minutes >= min_minutes),
    CONSTRAINT booking_rules_days_ahead_positive CHECK (max_days_ahead >= 1)
);

INSERT INTO booking_rules (open_time, close_time, step_minutes, min_minutes, max_minutes, max_days_ahead)
VALUES ('07:00', '20:00', 15, 15, 240, 30);