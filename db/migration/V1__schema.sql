-- Schema of the modular monolith. Each module owns its tables; there are no foreign keys
-- between modules, so that the tables can later move to separate databases (microservices).

-- product module
create table product (
    id          bigint         primary key,
    name        varchar(200)   not null,
    description varchar(2000)  not null,
    price       numeric(12, 2) not null check (price >= 0)
);

create table stock (
    product_id bigint  primary key references product (id),
    available  integer not null check (available >= 0)
);

create table reservation (
    order_id uuid        primary key,
    status   varchar(16) not null
);

create table reservation_item (
    order_id   uuid    not null references reservation (order_id) on delete cascade,
    line_no    integer not null,
    product_id bigint  not null,
    quantity   integer not null check (quantity > 0),
    primary key (order_id, line_no)
);

-- order module
create table orders (
    id                  uuid           primary key,
    customer_id         varchar(64)    not null,
    idempotency_key     varchar(64)    not null,
    total_price         numeric(12, 2) not null,
    ship_name           varchar(200)   not null,
    ship_street         varchar(200)   not null,
    ship_postal_code    varchar(20)    not null,
    ship_city           varchar(100)   not null,
    ship_country        varchar(2)     not null,
    status              varchar(16)    not null,
    cancellation_reason varchar(32),
    created_at          timestamptz    not null,
    constraint orders_idempotency_key_uq unique (customer_id, idempotency_key)
);

create table order_line (
    order_id   uuid           not null references orders (id) on delete cascade,
    line_no    integer        not null,
    product_id bigint         not null,
    quantity   integer        not null check (quantity > 0),
    unit_price numeric(12, 2) not null,
    primary key (order_id, line_no)
);

-- payment module
create table payment (
    id         uuid           primary key,
    order_id   uuid           not null unique,
    amount     numeric(12, 2) not null,
    status     varchar(16)    not null,
    created_at timestamptz    not null
);

-- transport module
create table shipment (
    id               uuid         primary key,
    order_id         uuid         not null unique,
    ship_name        varchar(200) not null,
    ship_street      varchar(200) not null,
    ship_postal_code varchar(20)  not null,
    ship_city        varchar(100) not null,
    ship_country     varchar(2)   not null,
    status           varchar(16)  not null,
    created_at       timestamptz  not null
);
