import { Navigate, Outlet, Route, Routes, useLocation } from 'react-router'
import { InspectionListPage } from './InspectionListPage'
import { InspectionPage } from './InspectionPage'
import { LoginPage } from './LoginPage'
import { setSession, useSession } from './session'

/** 주소를 더하면 백엔드의 WebPages.java에도 더한다. */
export function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route element={<SignedIn />}>
        <Route path="/inspections" element={<InspectionListPage />} />
        <Route path="/inspections/:id" element={<InspectionPage />} />
      </Route>
      <Route path="*" element={<Navigate to="/inspections" replace />} />
    </Routes>
  )
}

function SignedIn() {
  const session = useSession()
  const { pathname, search } = useLocation()
  if (!session) return <Navigate to="/login" replace state={{ from: pathname + search }} />
  return (
    <>
      <header className="top">
        <strong>DeteCam 점검 관리</strong>
        <span className="who">
          {session.email} ({session.role === 'admin' ? '관리자' : '점검자'})
        </span>
        <button onClick={() => setSession(null)}>로그아웃</button>
      </header>
      <main>
        <Outlet />
      </main>
    </>
  )
}
