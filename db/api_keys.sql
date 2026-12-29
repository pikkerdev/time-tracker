--changeset api_keys
create table api_keys(
  ${id},
  key text unique not null,
  name text not null default 'MCP',
  createdAt timestamptz not null default now()
);
