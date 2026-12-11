-- Anonymous visitor counting (admin dashboard). No IP, no user agent: only a random browser ID.
create table visitors (
    id uuid primary key,
    first_seen_at timestamptz not null,
    last_seen_at timestamptz not null
);

create index idx_visitors_last_seen on visitors (last_seen_at);

-- One row per visitor per day (Africa/Algiers) they opened the site; 2+ rows = regular visitor.
create table visitor_days (
    visitor_id uuid not null references visitors (id) on delete cascade,
    day date not null,
    primary key (visitor_id, day)
);
