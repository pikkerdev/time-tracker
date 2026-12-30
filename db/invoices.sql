--changeset invoices
create table invoices(
  ${id},
  customerId bigint not null references customers(id) on delete cascade,
  projectId bigint not null references projects(id) on delete cascade,
  timeEntryIds bigint[] not null,
  number text not null unique,
  amount decimal not null,
  vatAmount decimal not null,
  totalAmount decimal not null,
  createdAt date not null default now()::date
);

--changeset invoices.audit
alter table invoices drop column timeEntryIds;
alter table invoices drop column totalAmount;

--changeset invoices.alter
alter table invoices drop column number,
  drop column createdAt,
  add column date date not null default current_date,
  add column createdAt timestamptz not null default now(),
  add column createdBy bigint default get_app_user();

--changeset invoices.customerId:drop
alter table invoices drop column customerId;

--changeset invoices_project_idx
create index on invoices(projectId);

--changeset invoices.alter-add-description-comment
alter table invoices add column description text not null default '',
   add column comment text not null default '';

--changeset invoices.alter-add-dueDate-drop-comment
alter table invoices add column dueDate date,
  drop column comment;

--changeset invoices.update-dueDate
update invoices set dueDate = date + interval '14 days' where dueDate is null;

--changeset invoices.set-dueDate-not-null
alter table invoices alter column dueDate set not null;

--changeset invoices:app-can-delete
grant delete on invoices to app;

--changeset invoices.updatedAt
alter table invoices add column updatedAt timestamptz not null default now();

--changeset invoices.status
alter table invoices add column status text not null default 'CREATED';

--changeset invoices.rows-jsonb
alter table invoices add column rows jsonb not null default '[]';

--changeset invoices:amount
alter table invoices drop column amount;

--changeset invoices:vatAmount
alter table invoices drop column vatAmount;

--changeset invoices.title
alter table invoices add column title text not null default '';

--changeset invoices.revenueMonth
alter table invoices add column revenueMonth date;

--changeset invoices.paidAmount
alter table invoices add column paidAmount decimal not null default 0;

--changeset invoices.paidAmount:set-paid-invoices
-- total amount includes the default 24% VAT_RATE
update invoices set paidAmount = coalesce((
  select sum((r->>'amount')::numeric)
  from jsonb_array_elements(rows) r
), 0) * 1.24 where status = 'PAID';

--changeset invoices.fixedPrice
alter table invoices add column fixedPrice boolean not null default false;

--changeset invoices.debi
alter table invoices add column debiKey text unique,
  add column debiId text,
  add column debiNumber text;

--changeset invoices.rows:late-fee-type
update invoices set rows = (
  select jsonb_agg(case when r->>'vatFree' = 'true' then r || '{"type": "LATE_FEE"}' else r end - 'vatFree' order by n)
  from jsonb_array_elements(rows) with ordinality e(r, n)
) where rows @> '[{"vatFree": true}]';

--changeset invoices.debiState
alter table invoices add column debiState text,
  add column debiError text;
update invoices set debiState = case when debiId is null then 'QUEUED' else 'CREATED' end where debiKey is not null or debiId is not null;

--changeset invoices.debiUnpaid
alter table invoices add column debiUnpaid decimal;

--changeset invoices.debiBilled
alter table invoices add column debiBilled decimal;
