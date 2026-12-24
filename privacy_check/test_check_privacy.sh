#!/bin/sh
# 일부러 넣은 보기를 check_privacy.sh가 모두 잡아내는지, 멀쩡한 값을 잘못 잡지 않는지 본다.
# 돌리는 법: docker compose run --rm check_privacy sh /privacy_check/test_check_privacy.sh
# 시험용 DB를 따로 만들었다가 지운다. 점검이 든 DB는 건드리지 않는다. 주소는 모두 지어낸 것이다.
set -u
here=$(dirname "$0")
real=$PGDATABASE
test_database=privacy_check_test
FILES_FOLDER=$(mktemp -d)
export FILES_FOLDER
failed=0

clean_up() {
  PGDATABASE=$real psql --quiet --command "drop database if exists $test_database" 2> /dev/null
  rm -rf "$FILES_FOLDER"
}
trap clean_up EXIT
PGDATABASE=$real psql --quiet --command "drop database if exists $test_database" 2> /dev/null
PGDATABASE=$real psql --quiet --command "create database $test_database" || exit 2
export PGDATABASE=$test_database

check() {
  output=$(sh "$here/check_privacy.sh" 2>&1)
  code=$?
}

# expect 이름 나와야_하는_말
expect() {
  check
  if [ "$code" = 1 ] && printf '%s\n' "$output" | grep -qF -- "$2"; then
    echo "잡음: $1"
  else
    echo "놓침: $1 (끝 번호 $code)"
    printf '%s\n' "$output"
    failed=1
  fi
}

# expect_clean 이름
expect_clean() {
  check
  if [ "$code" = 0 ]; then
    echo "통과: $1"
  else
    echo "잘못 잡음: $1 (끝 번호 $code)"
    printf '%s\n' "$output"
    failed=1
  fi
}

sql() {
  psql --quiet --set ON_ERROR_STOP=1 --command "$1" || exit 2
}

in_table() {
  sql "truncate sample; insert into sample (value) values ('$2')"
  expect "표, $1" "$3"
}

in_file() {
  printf "$2" > "$FILES_FOLDER/sample"
  expect "파일, $1" "$3"
  rm "$FILES_FOLDER/sample"
}

numbers=$(seq -s, 1 26)
pairs=$(seq 1 26 | sed 's/.*/[0.1,0.2]/' | paste -sd, -)
long_text=$(printf '%0200d' 0)

sql 'create table sample (id bigint generated always as identity, value jsonb)'
sql "insert into sample (value) values ('{\"oui\": \"02:00:00\", \"mac_hash\": \"5f2c9e01b7d4a833\", \"csi_available\": true,
  \"suspect_desks\": [], \"features\": [$(seq -s, 1 25)], \"at\": \"2026-12-24T10:00:00+09:00\",
  \"sha256\": \"ca56847038f3f329524caec5a86e14865f49918d68094c90dd021a5e67b927f6\",
  \"inspection_id\": \"7c0e2f4a-5b1d-4e8f-9a36-1d2c3b4a5f60\", \"note\": \"공유기 옆에서 찾음\"}')"
printf '{"planes": [{"type": "wall", "point": [0.0, 2.6, 1.2], "normal": [1.0, 0.0, 0.0]}]}' > "$FILES_FOLDER/outline.json"
expect_clean '계약에 있는 값'

in_table '쌍점 MAC' '{"reasons": ["주소가 02:00:00:00:00:01인 기기"]}' '.reasons[0]: MAC 주소 원본'
in_table '붙임표 MAC' '{"note": "02-00-00-AA-BB-01"}' '.note: MAC 주소 원본'
in_table '점 MAC' '{"note": "0200.0000.aabb"}' '.note: MAC 주소 원본'
in_table '구분 없는 MAC' '{"note": "02000000aabb"}' '.note: MAC 주소 원본'
in_table 'MAC 필드' '{"device": {"srcMac": "가림"}}' '.device.srcMac: 있으면 안 되는 이름'
in_table 'CSI 필드' '{"csi": 1}' '.csi: 있으면 안 되는 이름'
in_table '좌석 정보' '{"desks": []}' '.desks: 있으면 안 되는 이름'
in_table '소금값' '{"salt": "가림"}' '.salt: 있으면 안 되는 이름'
in_table '긴 숫자 목록' "{\"values\": [$numbers]}" '.values: 긴 숫자 목록'
in_table '실수와 허수의 목록' "{\"values\": [$pairs]}" '.values: 긴 숫자 목록'
in_table '글로 바꾼 자료' "{\"values\": \"$long_text\"}" '.values: 글로 바꾼 긴 자료'
sql 'truncate sample'

sql 'create table later (id bigint, mac_address text)'
expect '줄이 없는 표의 열 이름' 'later.mac_address: 있으면 안 되는 이름의 열'
sql 'drop table later; create table later (id bigint, attachment bytea)'
expect '파일을 넣는 열' 'later.attachment: 파일을 통째로 넣는 열'
sql 'drop table later'

in_file 'MAC' '{"planes": [], "note": "02:00:00:00:00:01"}' '.note: MAC 주소 원본'
in_file '좌석 정보' '{"planes": [], "desks": []}' '.desks: 있으면 안 되는 이름'
in_file '패킷 캡처' '\324\303\262\241\002\000\004\000' 'JSON 파일이 아님'
in_file 'JSON 뒤에 숨긴 자료' '{"planes": []}\000\001\002' 'JSON 파일이 아님'
expect_clean '보기를 모두 치운 뒤'

PGDATABASE=no_such_database check
if [ "$code" = 2 ]; then
  echo '통과: DB에 붙지 못하면 없다고 말하지 않음'
else
  echo "잘못됨: DB에 붙지 못했는데 끝 번호가 $code"
  failed=1
fi

[ "$failed" = 0 ] && echo '모두 맞습니다.'
exit "$failed"
