import { Link, useSearchParams } from 'react-router'
import { listInspections, listRooms } from './server_api'
import { useSession } from './session'
import { useLoaded } from './useLoaded'
import { SPACE, STATUS, time } from './wording'

export function InspectionListPage() {
  const isAdmin = useSession()?.role === 'admin'
  const [params, setParams] = useSearchParams()
  const room = params.get('room')
  const rooms = useLoaded(listRooms, 'rooms')
  const { data: inspections, error } = useLoaded(() => listInspections(room), room)

  return (
    <>
      <title>점검 목록 · DeteCam</title>
      <div className="heading">
        <h1>점검 목록</h1>
        <label>
          방
          <select value={room ?? ''} onChange={(event) => setParams(event.target.value ? { room: event.target.value } : {})}>
            <option value="">모든 방</option>
            {rooms.data?.map(({ id, name, space }) => (
              <option key={id} value={id}>{name} ({SPACE[space]})</option>
            ))}
          </select>
        </label>
      </div>
      {error && <p role="alert" className="error">{error}</p>}
      {!inspections && !error && <p className="quiet">불러오는 중</p>}
      {inspections?.length === 0 && (
        <p className="quiet">{room ? '이 방에서 볼 수 있는 점검이 없습니다.' : '아직 올라온 점검이 없습니다.'}</p>
      )}
      {!!inspections?.length && (
        <div className="scroll">
          <table>
            <thead>
              <tr>
                <th>점검한 때</th>
                <th>방</th>
                <th>공간</th>
                {isAdmin && <th>점검자</th>}
                <th>수신기</th>
                <th>잰 대역</th>
                <th className="number">카메라 의심</th>
                <th>상태</th>
              </tr>
            </thead>
            <tbody>
              {inspections.map((inspection) => (
                <tr key={inspection.inspection_id}>
                  <td>
                    <Link to={`/inspections/${inspection.inspection_id}`}>{time(inspection.phone_time_ms)}</Link>
                  </td>
                  <td>{inspection.room.name}</td>
                  <td>{SPACE[inspection.room.space]}</td>
                  {isAdmin && <td>{inspection.user.email}</td>}
                  <td>{inspection.serial}</td>
                  <td>{inspection.bands.map((band) => `${band} GHz`).join(', ') || '없음'}</td>
                  <td className="number">{inspection.camera_count}대</td>
                  <td>{STATUS[inspection.status]}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  )
}
