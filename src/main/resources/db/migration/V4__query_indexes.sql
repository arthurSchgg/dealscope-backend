create index offers_available_price_idx on offers(price,product_id) where available=true;
create index monitors_active_created_idx on monitors(created_at desc) where active=true;
create index notifications_created_idx on notifications(created_at desc);
