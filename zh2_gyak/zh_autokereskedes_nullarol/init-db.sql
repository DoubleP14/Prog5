CREATE TABLE car_dealer (
    id      BIGSERIAL PRIMARY KEY,
    name    VARCHAR(255) NOT NULL,
    address VARCHAR(255) NOT NULL
);

CREATE TABLE vehicle (
    id               BIGSERIAL PRIMARY KEY,
    brand            VARCHAR(100) NOT NULL,
    model            VARCHAR(100) NOT NULL,
    manufacture_year INTEGER      NOT NULL CHECK (manufacture_year >= 1886),
    price            INTEGER      NOT NULL CHECK (price >= 0),
    car_dealer_id    BIGINT       NOT NULL REFERENCES car_dealer (id)
);

INSERT INTO car_dealer (name, address) VALUES
    ('Pécsi Autóház', '7622 Pécs, Rákóczi út 10.'),
    ('Baranya Autó',  '7630 Pécs, Budai út 55.'),
    ('Szegedi Autó',  '6720 Szeged, Kossuth utca 3.');

-- A 3. kereskedésnek még nincs járműve.
INSERT INTO vehicle (brand, model, manufacture_year, price, car_dealer_id) VALUES
    ('Suzuki', 'Vitara',  2021, 7900000, 1),
    ('Skoda',  'Octavia', 2019, 6200000, 1),
    ('Toyota', 'Corolla', 2022, 8900000, 1),
    ('Opel',   'Astra',   2018, 4500000, 2);
