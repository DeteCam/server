import type { components } from './api_schema'
import { currentSession, setSession } from './session'

// 모양은 모두 openapi.json에서 만든 api_schema.ts에서 온다. API가 바뀌면 npm run generate로 다시 만든다
type Schemas = components['schemas']
export type Session = Schemas['LoginResponse']
export type Room = Schemas['Room']
export type InspectionSummary = Schemas['InspectionSummary']
export type Inspection = Schemas['InspectionDetail']
export type Outline = Schemas['Outline']
export type Estimate = Schemas['Estimate']
export type Observation = Schemas['Observation']
export type Measurement = Schemas['Measurement']

async function request<T>(path: string, body?: unknown): Promise<T> {
  const session = currentSession()
  let response: Response
  try {
    response = await fetch(`/api/v1${path}`, {
      method: body ? 'POST' : 'GET',
      headers: {
        ...(body ? { 'Content-Type': 'application/json' } : {}),
        ...(session ? { Authorization: `Bearer ${session.access_token}` } : {}),
      },
      body: body ? JSON.stringify(body) : undefined,
    })
  } catch {
    throw new Error('서버에 연결할 수 없습니다')
  }
  if (response.ok) return response.json()
  // 토큰이 끝났으면 로그인 화면으로 돌아간다
  if (response.status === 401 && session) setSession(null)
  const error: Partial<Schemas['ErrorBody']> = await response.json().catch(() => ({}))
  throw new Error(error.message ?? `서버가 ${response.status}로 답했습니다`)
}

export const login = (email: string, password: string) => request<Session>('/auth/login', { email, password })
export const listRooms = () => request<Room[]>('/rooms')
export const listInspections = (roomId: string | null) =>
  request<InspectionSummary[]>(`/inspections${roomId ? `?room_id=${encodeURIComponent(roomId)}` : ''}`)
export const getInspection = (id: string) => request<Inspection>(`/inspections/${encodeURIComponent(id)}`)
export const getOutline = (id: string) => request<Outline>(`/inspections/${encodeURIComponent(id)}/outline`)
