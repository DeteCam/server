-- 모든 표의 열 이름, 열 종류, 값을 훑는다. 표를 새로 만들어도 저절로 들어간다.
\ir rules.sql

select format('%s.%s: %s', table_name, column_name,
              case when data_type in ('bytea', 'oid') then '파일을 통째로 넣는 열' else '있으면 안 되는 이름의 열' end)
from information_schema.columns
where table_schema not in ('pg_catalog', 'information_schema')
  and (data_type in ('bytea', 'oid') or pg_temp.bad_name(column_name))
order by 1;

select format($query$
    select %L || ' ' || coalesce(to_jsonb(t) ->> 'id', t.ctid::text) || '번 줄 ' || found.place || ': ' || found.why
    from %I.%I t, pg_temp.search(to_jsonb(t)) found
    order by 1$query$, table_name, table_schema, table_name)
from information_schema.tables
where table_type = 'BASE TABLE' and table_schema not in ('pg_catalog', 'information_schema')
order by table_name
\gexec
