import type { InspectionSummary, Measurement, Observation, Room } from './server_api'

// 서버와 주고받는 값을 화면에 보일 말로 바꾼다. 뜻은 앱과 수신기의 API 필드 문서와 같다
export const SPACE: Record<Room['space'], string> = {
  exam: '시험실',
  lodging: '숙소',
  toilet: '화장실',
  changing: '탈의실',
  bath: '목욕탕',
}

export const STATUS: Record<InspectionSummary['status'], string> = { open: '진행 중', done: '마침', aborted: '그만둠' }

export const JUDGED: Record<Observation['judged'], string> = {
  camera: '카메라 의심',
  unsure: '애매함',
  other: '카메라 아님',
}

export const CONFIDENCE = { high: '믿을 만함', low: '믿기 어려움' }

export const FAIL_REASON: Record<NonNullable<Measurement['fail_reason']>, string> = {
  no_signal: '기기의 신호가 없었음',
  few_packets: '패킷이 모자랐음',
  head_stuck: '머리가 걸려 자세를 맞추지 못함',
  undervoltage: '전압이 모자랐음',
  compute: '재기는 했지만 계산에 실패함',
  internal: '수신기의 프로그램에 문제가 생김',
}

export const CONFIRMED = { found: '찾음', not_found: '아님', unknown: '모름' }

const DATE = new Intl.DateTimeFormat('ko-KR', { dateStyle: 'medium', timeStyle: 'short' })
export const time = (ms: number) => DATE.format(ms)
export const meters = (value: number) => `${value.toFixed(2)} m`
