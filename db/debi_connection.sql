--changeset debi_connection
create table debi_connection(
  ${id},
  url text not null,
  apiKey text not null,
  companyId text not null,
  companyName text not null,
  enabled boolean not null default true,
  syncedAt timestamptz,
  syncError text,
  createdAt timestamptz not null default now()
);
