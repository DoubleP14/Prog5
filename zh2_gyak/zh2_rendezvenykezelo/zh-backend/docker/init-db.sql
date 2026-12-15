CREATE TABLE event (
    id         BIGSERIAL PRIMARY KEY,
    title      VARCHAR(255) NOT NULL,
    location   VARCHAR(255) NOT NULL,
    start_date TIMESTAMP    NOT NULL,
    capacity   INTEGER      NOT NULL CHECK (capacity > 0),
    cancelled  BOOLEAN      NOT NULL
);

CREATE TABLE participant (
    id           BIGSERIAL PRIMARY KEY,
    name         VARCHAR(255) NOT NULL,
    email        VARCHAR(255) NOT NULL UNIQUE,
    organization VARCHAR(255) NOT NULL
);

CREATE TABLE event_participant (
    event_id       BIGINT NOT NULL REFERENCES event (id),
    participant_id BIGINT NOT NULL REFERENCES participant (id) ON DELETE CASCADE,
    PRIMARY KEY (event_id, participant_id)
);

INSERT INTO event (title, location, start_date, capacity, cancelled) VALUES
    ('Java fejlesztői meetup',        'Pécs, Zsolnay Negyed',     '2027-03-15 18:00:00', 40, false),
    ('Spring Boot workshop',          'Budapest, BME Q épület',   '2027-04-02 09:00:00', 20, false),
    ('Angular kezdőknek',             'Pécs, PTE MIK',            '2027-04-20 14:00:00', 2,  false),
    ('DevOps nap',                    'Budapest, Bálna',          '2027-05-10 10:00:00', 100, true),
    ('Adatbázis-optimalizálás',       'Szeged, SZTE TTIK',        '2026-10-05 16:00:00', 30, false),
    ('Felhő architektúrák',           'Debrecen, DE IK',          '2027-06-01 09:30:00', 50, false);

INSERT INTO participant (name, email, organization) VALUES
    ('Kovács Anna',   'kovacs.anna@example.com',   'PTE'),
    ('Nagy Péter',    'nagy.peter@example.com',    'BME'),
    ('Szabó Eszter',  'szabo.eszter@example.com',  'Evosoft'),
    ('Tóth Gergely',  'toth.gergely@example.com',  'EPAM'),
    ('Horváth Lilla', 'horvath.lilla@example.com', 'SZTE');

-- A 3. rendezvény (capacity = 2) betelt, a 6. rendezvényre még senki nem jelentkezett.
INSERT INTO event_participant (event_id, participant_id) VALUES
    (1, 1), (1, 2), (1, 3),
    (2, 2), (2, 4),
    (3, 1), (3, 5),
    (4, 3),
    (5, 4);
