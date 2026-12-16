CREATE SEQUENCE data_centers_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE servers_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE warranty_cards_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE clients_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE rentals_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE data_centers (
    id BIGINT PRIMARY KEY DEFAULT nextval('data_centers_seq'),
    name VARCHAR(120) NOT NULL UNIQUE,
    location VARCHAR(200) NOT NULL
);
CREATE TABLE clients (
    id BIGINT PRIMARY KEY DEFAULT nextval('clients_seq'),
    name VARCHAR(160) NOT NULL,
    email VARCHAR(200) NOT NULL UNIQUE
);
CREATE TABLE servers (
    id BIGINT PRIMARY KEY DEFAULT nextval('servers_seq'),
    hostname VARCHAR(120) NOT NULL UNIQUE,
    cpu_cores INTEGER NOT NULL CHECK (cpu_cores > 0),
    ram_gb INTEGER NOT NULL CHECK (ram_gb > 0),
    status VARCHAR(30) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    data_center_id BIGINT NOT NULL REFERENCES data_centers(id)
);
CREATE TABLE warranty_cards (
    id BIGINT PRIMARY KEY DEFAULT nextval('warranty_cards_seq'),
    serial_number VARCHAR(100) NOT NULL UNIQUE,
    valid_until DATE NOT NULL,
    server_id BIGINT NOT NULL UNIQUE REFERENCES servers(id) ON DELETE CASCADE
);
CREATE TABLE rentals (
    id BIGINT PRIMARY KEY DEFAULT nextval('rentals_seq'),
    start_date DATE NOT NULL,
    end_date DATE,
    monthly_price NUMERIC(12,2) NOT NULL CHECK (monthly_price > 0),
    client_id BIGINT NOT NULL REFERENCES clients(id),
    server_id BIGINT NOT NULL REFERENCES servers(id),
    CHECK (end_date IS NULL OR end_date >= start_date),
    UNIQUE (server_id, client_id, start_date)
);
CREATE INDEX idx_servers_status ON servers(status);
CREATE INDEX idx_rentals_client ON rentals(client_id);
CREATE INDEX idx_rentals_server ON rentals(server_id);
