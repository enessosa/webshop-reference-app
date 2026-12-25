-- Event Publication Registry of Spring Modulith (spring-modulith-starter-jpa).
-- An event is stored in the same transaction as the business change and deleted once every
-- listener has completed it (spring.modulith.events.completion-mode=delete). Publications that
-- are still incomplete at startup are sent again, so no shipment is lost after a crash.
create table event_publication (
    id                     uuid         primary key,
    listener_id            text         not null,
    event_type             text         not null,
    serialized_event       text         not null,
    publication_date       timestamptz  not null,
    completion_date        timestamptz,
    status                 varchar(16),
    completion_attempts    integer      not null default 0,
    last_resubmission_date timestamptz
);
create index event_publication_by_completion_date_idx on event_publication (completion_date);

-- only used with completion-mode=archive; created so that the schema validation passes
create table event_publication_archive (
    id                     uuid         primary key,
    listener_id            text         not null,
    event_type             text         not null,
    serialized_event       text         not null,
    publication_date       timestamptz  not null,
    completion_date        timestamptz,
    status                 varchar(16),
    completion_attempts    integer      not null default 0,
    last_resubmission_date timestamptz
);
