create table favorites (
    product_id uuid primary key references products(id),
    created_at timestamptz not null
);
alter table notifications add column email_sent_at timestamptz;
create index notification_pending_email_idx on notifications(created_at) where email_sent_at is null;
