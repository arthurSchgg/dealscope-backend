create table external_selections (
 id uuid primary key,
 product_id uuid not null references products(id),
 provider varchar(30) not null,
 remote_id varchar(100) not null,
 offer_key varchar(64) not null,
 last_attempt_at timestamptz not null,
 unique(provider,remote_id,offer_key)
);
create index external_selections_product_idx on external_selections(product_id,last_attempt_at);
create table external_usage (
 provider varchar(30) not null,
 month_key varchar(7) not null,
 calls integer not null check(calls>=0),
 primary key(provider,month_key)
);
