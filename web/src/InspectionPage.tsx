import { Link, useParams } from 'react-router'
import { RoomPlan } from './RoomPlan'
import { directionInRoom, findRoomFrame, toRoom, type RoomFrame } from './room_frame'
import { getInspection, getOutline, type Estimate, type Inspection } from './server_api'
import { useLoaded } from './useLoaded'
import { CONFIDENCE, CONFIRMED, FAIL_REASON, JUDGED, meters, SPACE, STATUS, time } from './wording'

const AR_AXES: RoomFrame = { turnDeg: 0, corner: [0, 0, 0] }

export function InspectionPage() {
  const { id = '' } = useParams()
  const { data, error } = useLoaded(async () => {
    const inspection = await getInspection(id)
    // 윤곽 파일만 없어졌을 때도 나머지 결과는 보인다
    return { inspection, outline: inspection.has_outline ? await getOutline(id).catch(() => null) : null }
  }, id)
  if (error) return <p role="alert" className="error">{error}</p>
  if (!data) return <p className="quiet">불러오는 중</p>

  const { inspection, outline } = data
  const { room, estimates, observations } = inspection
  const found = outline && findRoomFrame(outline.planes, room.size)
  const frame = found ?? AR_AXES
  const cameras = observations.filter((device) => device.judged === 'camera')
  const located = new Map(estimates.map((estimate) => [estimate.device_id, estimate]))
  const measurements = observations.flatMap((device) => device.measurements)
    .sort((a, b) => a.measure_id - b.measure_id)

  return (
    <article>
      <title>{`점검 보고서 ${room.name} ${time(inspection.phone_time_ms)}`}</title>
      <div className="heading">
        <h1>{room.name}</h1>
        <Link className="screen-only" to="/inspections">점검 목록</Link>
        <button className="screen-only" onClick={() => window.print()}>보고서로 인쇄</button>
      </div>
      <dl className="facts">
        <Fact name="점검한 때">
          {time(inspection.phone_time_ms)}
          {inspection.ended_at != null && ` ~ ${time(inspection.ended_at)}`}
        </Fact>
        <Fact name="상태">{STATUS[inspection.status]}</Fact>
        <Fact name="공간">{SPACE[room.space]}, {room.size.join(' × ')} m</Fact>
        <Fact name="점검자">{inspection.user.email}</Fact>
      </dl>

      <section>
        <h2>결과</h2>
        {inspection.status === 'aborted' && <p>도중에 그만둔 점검입니다. 재지 못한 자리나 기기가 있을 수 있습니다.</p>}
        {cameras.length === 0 && <p>카메라로 의심한 기기가 없습니다. 카메라가 없다는 뜻은 아닙니다.</p>}
        <ul className="results">
          {cameras.map((device) => (
            <li key={device.device_id}>
              <strong>기기 {device.device_id}</strong>: 카메라일 확률 {Math.round(device.camera_prob * 100)}%.{' '}
              <Whereabouts estimate={located.get(device.device_id)} />
            </li>
          ))}
        </ul>
      </section>

      <section>
        <h2>방 평면</h2>
        {!found && <p>방 윤곽{inspection.has_outline && !outline ? '을 불러오지 못해' : '이 없어'} 벽을 그리지 못했습니다. 자리와 추정 위치는 앱의 좌표 그대로입니다.</p>}
        <RoomPlan frame={frame} size={found ? room.size : null} outline={outline} spots={inspection.spots}
          estimates={estimates} />
      </section>

      {estimates.length > 0 && (
        <section>
          <h2>추정 위치</h2>
          <div className="scroll">
            <table>
              <thead>
                <tr>
                  <th>기기</th>
                  <th className="number">가로</th>
                  <th className="number">세로</th>
                  <th className="number">{found ? '바닥에서 높이' : '높이'}</th>
                  <th className="number">퍼짐</th>
                  <th>신뢰도</th>
                  <th>본 자리와 방향</th>
                  <th>확인 결과</th>
                </tr>
              </thead>
              <tbody>
                {estimates.map((estimate) => (
                  <tr key={estimate.device_id}>
                    <td>기기 {estimate.device_id}</td>
                    {toRoom(frame, estimate.x, estimate.y, estimate.z).map((value, axis) => (
                      <td key={axis} className="number">{meters(value)}</td>
                    ))}
                    <td className="number">{meters(estimate.map_spread_m)}</td>
                    <td className={estimate.confidence === 'low' ? 'doubtful' : undefined}>
                      {CONFIDENCE[estimate.confidence]}
                    </td>
                    <td>
                      {estimate.from_spot}번 자리에서 수평 {directionInRoom(frame, estimate.azimuth).toFixed(1)}°,
                      수직 {estimate.elevation.toFixed(1)}°
                    </td>
                    <td>
                      {estimate.confirmed ? CONFIRMED[estimate.confirmed] : '아직 없음'}
                      {estimate.note && ` (${estimate.note})`}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <p className="quiet">
            {found && '가로와 세로는 평면 그림의 눈금과 같습니다. '}
            수평 방향은 그림의 오른쪽이 0°이고 시계 반대 방향으로 커집니다. 수직 방향은 위쪽이 양수입니다.
          </p>
        </section>
      )}

      <section>
        <h2>잰 기록</h2>
        {measurements.length === 0 ? <p>잰 기록이 없습니다.</p> : (
          <div className="scroll">
            <table>
              <thead>
                <tr>
                  <th>측정</th>
                  <th>자리</th>
                  <th>기기</th>
                  <th>결과</th>
                  <th className="number">방향 퍼짐</th>
                  <th>신뢰도</th>
                </tr>
              </thead>
              <tbody>
                {measurements.map((measurement) => (
                  <tr key={measurement.measure_id}>
                    <td>{measurement.measure_id}번</td>
                    <td>{measurement.spot}번</td>
                    <td>기기 {measurement.device_id}</td>
                    <td className={measurement.state === 'failed' ? 'doubtful' : undefined}>
                      {measurement.state === 'done' ? '성공'
                        : `실패: ${measurement.fail_reason ? FAIL_REASON[measurement.fail_reason] : '이유 모름'}`}
                    </td>
                    <td className="number">
                      {measurement.map_spread_deg != null && `${measurement.map_spread_deg.toFixed(1)}°`}
                    </td>
                    <td className={measurement.confidence === 'low' ? 'doubtful' : undefined}>
                      {measurement.confidence && CONFIDENCE[measurement.confidence]}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <section>
        <h2>관측한 기기</h2>
        {observations.length === 0 ? <p>관측한 기기가 없습니다.</p> : (
          <div className="scroll">
            <table>
              <thead>
                <tr>
                  <th>기기</th>
                  <th>판정</th>
                  <th className="number">카메라 확률</th>
                  <th>근거</th>
                  <th>대역, 채널</th>
                  <th>제조사 번호</th>
                  <th className="number">초당 패킷</th>
                  <th>방향 측정</th>
                </tr>
              </thead>
              <tbody>
                {observations.map((device) => (
                  <tr key={device.device_id}>
                    <td>기기 {device.device_id}</td>
                    <td>{JUDGED[device.judged]}</td>
                    <td className="number">{Math.round(device.camera_prob * 100)}%</td>
                    <td>{device.reasons.join(', ')}</td>
                    <td>{device.band} GHz, {device.channel}</td>
                    <td>{device.oui}</td>
                    <td className="number">{device.pps.toFixed(1)}</td>
                    <td>{device.csi_available ? '됨' : '안 됨'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <Versions inspection={inspection} />
    </article>
  )
}

function Whereabouts({ estimate }: { estimate?: Estimate }) {
  if (!estimate) return <>위치를 구하지 못했습니다.</>
  return (
    <>
      위치를 구했습니다(<span className={estimate.confidence === 'low' ? 'doubtful' : undefined}>
        {CONFIDENCE[estimate.confidence]}
      </span>).
      {estimate.suspect_desks.length > 0 &&
        ` 의심 책상 ${estimate.suspect_desks.length}곳을 그림에 순위대로 표시했습니다.`}
    </>
  )
}

function Versions({ inspection: { receiver, model, calibration, estimates } }: { inspection: Inspection }) {
  const methods = [...new Set(estimates.map((estimate) => estimate.method_ver))]
  return (
    <section>
      <h2>쓴 장비와 버전</h2>
      <dl className="facts">
        <Fact name="수신기">{receiver.serial}{receiver.hw_rev && ` (${receiver.hw_rev})`}</Fact>
        <Fact name="판별 모델">{model ? model.version : '없음'}</Fact>
        <Fact name="위치 추정기">{methods.join(', ') || '없음'}</Fact>
        <Fact name="보정표">
          {calibration.map(({ band, surface, version }) =>
            `${band} GHz ${surface === 'metal' ? '금속' : '유전체'} ${version}판`).join(', ') || '없음'}
        </Fact>
      </dl>
    </section>
  )
}

function Fact({ name, children }: { name: string; children: React.ReactNode }) {
  return (
    <div>
      <dt>{name}</dt>
      <dd>{children}</dd>
    </div>
  )
}
