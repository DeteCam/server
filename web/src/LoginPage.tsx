import { useActionState } from 'react'
import { Navigate, useLocation } from 'react-router'
import { login } from './server_api'
import { setSession, useSession } from './session'

export function LoginPage() {
  const session = useSession()
  const from: string = useLocation().state?.from ?? '/inspections'
  const [failed, submit, sending] = useActionState(async (_: { email: string; why: string } | null, form: FormData) => {
    const email = String(form.get('email'))
    try {
      setSession(await login(email, String(form.get('password'))))
      return null
    } catch (error) {
      return { email, why: (error as Error).message }
    }
  }, null)

  if (session) return <Navigate to={from} replace />
  return (
    <main className="login">
      <title>로그인 · DeteCam</title>
      <h1>DeteCam 점검 관리</h1>
      <form action={submit}>
        <label>
          메일
          <input name="email" type="email" autoComplete="username" defaultValue={failed?.email} required autoFocus />
        </label>
        <label>
          비밀번호
          <input name="password" type="password" autoComplete="current-password" required />
        </label>
        {failed && <p role="alert" className="error">{failed.why}</p>}
        <button className="primary" disabled={sending}>{sending ? '확인하는 중' : '로그인'}</button>
      </form>
    </main>
  )
}
