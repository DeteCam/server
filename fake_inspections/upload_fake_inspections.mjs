// 이 폴더의 가짜 점검을 앱과 같은 차례로 서버에 올린다. 몇 번을 돌려도 점검은 파일마다 하나다.
// 돌리는 법: docker compose run --rm fake_inspections
import { readdir, readFile } from 'node:fs/promises'

const { SERVER_URL, DETECAM_INSPECTOR_EMAIL: email, DETECAM_INSPECTOR_PASSWORD: password } = process.env
const folder = new URL('.', import.meta.url)
let token

async function send(method, path, body) {
  const response = await fetch(`${SERVER_URL}/api/v1${path}`, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token && { Authorization: `Bearer ${token}` }) },
    body: body && JSON.stringify(body),
  })
  const text = await response.text()
  if (!response.ok) throw new Error(`${method} ${path}: ${response.status} ${text}`)
  return text ? JSON.parse(text) : null
}

async function upload(file) {
  const { room, inspection, outline, spots, observations, estimates, finish } =
    JSON.parse(await readFile(new URL(file, folder), 'utf8'))
  const { id: room_id } = await send('POST', '/rooms', room)
  await send('POST', '/inspections', { ...inspection, room_id })
  const path = `/inspections/${inspection.inspection_id}`
  await send('PUT', `${path}/outline`, outline)
  await send('POST', `${path}/spots`, { spots })
  await send('POST', `${path}/observations`, { observations })
  await send('POST', `${path}/estimates`, { estimates })
  await send('PUT', path, finish)
  console.log(`올림: ${room.name} (${file})`)
}

token = (await send('POST', '/auth/login', { email, password })).access_token
for (const file of (await readdir(folder)).filter((name) => name.endsWith('.json')).sort()) await upload(file)
console.log(`이 계정이 볼 수 있는 점검: ${(await send('GET', '/inspections')).length}건`)
