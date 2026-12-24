-- 무엇을 찾는지 정한 규칙. 표와 파일에 똑같이 쓴다. pg_temp의 함수라 연결을 끊으면 사라진다.

-- 있으면 안 되는 이름인가. 계약에 있는 세 이름만 봐준다.
create function pg_temp.bad_name(name text) returns boolean language sql as $$
    select lower(name) not in ('mac_hash', 'csi_available', 'suspect_desks')
       and lower(regexp_replace(name, '([a-z0-9])([A-Z])', '\1_\2', 'g'))
           ~ '(^|_)(mac|macs|bssid|address|addresses|csi|pcap|capture|captures|packets|salt|seat|seats|desk|desks)(_|$)'
$$;

-- JSON 하나를 끝까지 훑어, 이상한 곳과 이유를 준다.
create function pg_temp.search(document jsonb) returns table (place text, why text) language sql as $$
    with recursive node(place, name, value) as (
        select '', null::text, document
        union all
        select node.place || inner_node.step, inner_node.name, inner_node.value
        from node, lateral (
            select '.' || key, key, value
            from jsonb_each(case jsonb_typeof(node.value) when 'object' then node.value else '{}' end)
            union all
            select '[' || number - 1 || ']', null, value
            from jsonb_array_elements(case jsonb_typeof(node.value) when 'array' then node.value else '[]' end)
                 with ordinality as item(value, number)
        ) as inner_node(step, name, value)
    ), content as (
        select place, name, value, jsonb_typeof(value) as type, value #>> '{}' as words from node
    )
    select place, '있으면 안 되는 이름의 필드' from content where pg_temp.bad_name(name)
    union all
    -- 02:00:00:00:00:01, 02-00-00-00-00-01, 0200.0000.0001, 020000000001
    select place, 'MAC 주소 원본' from content where type = 'string' and (
        words ~* '(^|[^0-9a-f])([0-9a-f]{2}[:-]){5}[0-9a-f]{2}($|[^0-9a-f])'
        or words ~* '(^|[^0-9a-f])[0-9a-f]{4}\.[0-9a-f]{4}\.[0-9a-f]{4}($|[^0-9a-f])'
        or words ~* '^[0-9a-f]{12}$')
    union all
    -- 계약에서 가장 긴 것은 sha256의 64자다
    select place, '글로 바꾼 긴 자료(CSI나 캡처일 수 있음)' from content
    where type = 'string' and words ~ '[A-Za-z0-9+/=_-]{200}'
    union all
    -- 계약에서 가장 긴 숫자 목록은 features의 25개다. [실수, 허수] 짝의 목록도 본다
    select place, '긴 숫자 목록(CSI일 수 있음)' from content
    where type = 'array' and jsonb_array_length(value) > 25
      and (jsonb_typeof(value -> 0) = 'number'
           or jsonb_typeof(value -> 0) = 'array' and jsonb_array_length(value -> 0) = 2)
$$;
