#!/bin/sh
# DB의 모든 표와 저장한 파일에 MAC 주소 원본, CSI, 패킷 캡처, 좌석 정보가 없는지 훑는다(서버 스펙 NFR-1, R10).
# 돌리는 법: docker compose run --rm check_privacy
# 찾은 값은 보이지 않고 있는 곳만 알린다. 끝 번호는 0 없음, 1 찾음, 2 검사를 끝내지 못함이다.
# DB는 PGHOST, PGUSER, PGPASSWORD, PGDATABASE로 고르고, 파일은 FILES_FOLDER에서 찾는다. 아무것도 고치지 않는다.
set -u
folder=${FILES_FOLDER:-/files}
here=$(dirname "$0")
found=$(mktemp)
trap 'rm -f "$found"' EXIT

stop() {
  echo "검사를 끝내지 못했습니다: $1" >&2
  exit 2
}

ask() {
  psql --no-psqlrc --quiet --tuples-only --no-align --set ON_ERROR_STOP=1 "$@"
}

# ---------------------------------------------------------------- DB
rows=$(ask --file "$here/search_tables.sql") || stop 'DB를 읽지 못했습니다'
[ -z "$rows" ] || printf '%s\n' "$rows" >> "$found"
tables=$(ask --command "select count(*) from information_schema.tables
  where table_type = 'BASE TABLE' and table_schema not in ('pg_catalog', 'information_schema')") || stop 'DB를 읽지 못했습니다'

# ---------------------------------------------------------------- 파일
[ -d "$folder" ] || stop "$folder 폴더가 없습니다"
list=$(find "$folder" -type f) || stop "$folder 폴더를 읽지 못했습니다"
files=0
while IFS= read -r file; do
  [ -n "$file" ] || continue
  files=$((files + 1))
  [ -r "$file" ] || stop "$file 파일을 읽지 못했습니다"
  # 서버가 두는 파일은 모두 JSON이다. 캡처처럼 JSON이 아닌 파일은 그 자체로 이상하다
  if ! tr -d '\000' < "$file" | cmp -s - "$file" ||
     ! rows=$(FILE="$file" ask --file "$here/search_file.sql" 2> /dev/null); then
    printf '%s: JSON 파일이 아님(캡처일 수 있음)\n' "$file" >> "$found"
  elif [ -n "$rows" ]; then
    printf '%s\n' "$rows" | sed "s|^|$file |" >> "$found"
  fi
done <<LIST
$list
LIST

echo "표 ${tables}개와 파일 ${files}개를 훑었습니다."
if [ -s "$found" ]; then
  cat "$found"
  echo "있으면 안 되는 것을 $(wc -l < "$found" | tr -d ' ')곳에서 찾았습니다."
  exit 1
fi
echo '개인정보로 의심되는 것이 없습니다.'
