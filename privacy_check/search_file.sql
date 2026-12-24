-- 환경 변수 FILE의 JSON 파일 하나를 훑는다. JSON이 아니면 오류로 끝난다.
\ir rules.sql
\set content `cat "$FILE"`
select place || ': ' || why from pg_temp.search((:'content')::jsonb) order by 1;
