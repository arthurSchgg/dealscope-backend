create table products (
 id uuid primary key, name varchar(200) not null, brand varchar(100) not null,
 model varchar(120) not null, category varchar(100) not null, variant varchar(120) not null,
 identity_key varchar(400) not null unique, image_url varchar(1000)
);
create table product_specs (
 product_id uuid not null references products(id), spec_key varchar(80) not null, spec_value varchar(200) not null,
 primary key(product_id,spec_key)
);
create table offers (
 id uuid primary key, product_id uuid not null references products(id), store varchar(100) not null,
 external_id varchar(160) not null, url varchar(1000) not null, price numeric(12,2) not null check(price>=0),
 shipping numeric(12,2) check(shipping>=0), available boolean not null, checked_at timestamptz not null,
 unique(store,external_id)
);
create index offers_product_idx on offers(product_id);
create table price_history (
 id uuid primary key, offer_id uuid not null references offers(id), price numeric(12,2) not null,
 shipping numeric(12,2), available boolean not null, observed_at timestamptz not null
);
create index history_offer_time_idx on price_history(offer_id,observed_at);
create table monitors (
 id uuid primary key, product_id uuid not null unique references products(id), group_name varchar(100) not null,
 target_price numeric(12,2), active boolean not null, created_at timestamptz not null
);
create table notifications (
 id uuid primary key, monitor_id uuid not null references monitors(id) on delete cascade,
 message varchar(500) not null, created_at timestamptz not null, read_at timestamptz
);
