import { useSyncExternalStore } from 'react'
import type { Session } from './server_api'

// 토큰은 이 탭에만 두고, 탭을 닫으면 사라진다
const KEY = 'detecam-session'
const listeners = new Set<() => void>()
let current: Session | null = JSON.parse(sessionStorage.getItem(KEY) ?? 'null')

export const currentSession = () => current

export function setSession(session: Session | null) {
  current = session
  if (session) sessionStorage.setItem(KEY, JSON.stringify(session))
  else sessionStorage.removeItem(KEY)
  listeners.forEach((listener) => listener())
}

export function useSession() {
  return useSyncExternalStore((listener) => {
    listeners.add(listener)
    return () => listeners.delete(listener)
  }, currentSession)
}
