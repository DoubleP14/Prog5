CREATE TABLE project (
    id             BIGSERIAL PRIMARY KEY,
    name           VARCHAR(255) NOT NULL,
    location       VARCHAR(255) NOT NULL,
    deadline       DATE         NOT NULL,
    max_volunteers INTEGER      NOT NULL CHECK (max_volunteers > 0),
    closed         BOOLEAN      NOT NULL
);

CREATE TABLE volunteer (
    id    BIGSERIAL PRIMARY KEY,
    name  VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    phone VARCHAR(50)  NOT NULL
);

-- N-M kapcsolat: kapcsolotabla
CREATE TABLE project_volunteer (
    project_id   BIGINT NOT NULL REFERENCES project (id),
    volunteer_id BIGINT NOT NULL REFERENCES volunteer (id) ON DELETE CASCADE,
    PRIMARY KEY (project_id, volunteer_id)
);

-- 1-N kapcsolat: a "sok" oldal tablajaban van az idegen kulcs
CREATE TABLE task (
    id          BIGSERIAL PRIMARY KEY,
    description VARCHAR(255) NOT NULL,
    done        BOOLEAN      NOT NULL,
    project_id  BIGINT       NOT NULL REFERENCES project (id)
);

INSERT INTO project (name, location, deadline, max_volunteers, closed) VALUES
    ('Parktakarítás',       'Pécs, Balokány-liget',  '2027-04-10', 20, false),
    ('Kutyamenhely-építés', 'Pécs, Megyeri út',      '2027-05-20', 2,  false),
    ('Ételosztás',          'Budapest, Blaha tér',   '2027-12-20', 30, false),
    ('Faültetés',           'Orfű',                  '2027-03-15', 15, true),
    ('Könyvgyűjtés',        'Pécs, Tudásközpont',    '2026-09-01', 10, false);

INSERT INTO volunteer (name, email, phone) VALUES
    ('Kiss Márta',   'kiss.marta@example.com',   '+36301111111'),
    ('Varga Bence',  'varga.bence@example.com',  '+36302222222'),
    ('Molnár Dóra',  'molnar.dora@example.com',  '+36303333333');

INSERT INTO project_volunteer (project_id, volunteer_id) VALUES (1, 1), (2, 1), (2, 2);

INSERT INTO task (description, done, project_id) VALUES
    ('Zsákok beszerzése', true, 1),
    ('Csoportok beosztása', false, 1);
