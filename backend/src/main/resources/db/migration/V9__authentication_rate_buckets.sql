CREATE TABLE authentication_rate_buckets (
    key_hash varchar(64) NOT NULL,
    window_start timestamptz NOT NULL,
    request_count bigint NOT NULL CHECK (request_count > 0),
    PRIMARY KEY (key_hash, window_start)
);

CREATE INDEX authentication_rate_buckets_window_start_idx
    ON authentication_rate_buckets (window_start);
