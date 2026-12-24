import { toRoom, type RoomFrame } from './room_frame'
import type { Estimate, Inspection, Outline } from './server_api'
import { CONFIDENCE, meters } from './wording'

interface Props {
  frame: RoomFrame
  /** 방 윤곽을 찾지 못했으면 null. 그때는 벽을 그리지 않는다. */
  size: number[] | null
  outline: Outline | null
  spots: Inspection['spots']
  estimates: Estimate[]
}

type Place = [number, number]

/** 위에서 내려다본 방. 오른쪽이 가로, 위쪽이 세로이고 눈금 하나가 1 m다. */
export function RoomPlan({ frame, size, outline, spots, estimates }: Props) {
  // 화면의 y는 아래로 커지므로 뒤집는다. 뒤집지 않으면 방이 거울에 비친 모양이 된다
  const at = (x: number, y: number): Place => {
    const [across, along] = toRoom(frame, x, y, 0)
    return [across, -along]
  }
  const shape = (points: number[][]) => points.map(([x, y]) => at(x!, y!).join()).join(' ')
  const zoneCorners = ({ zone: { min, max } }: Estimate) =>
    [[min[0]!, min[1]!], [max[0]!, min[1]!], [max[0]!, max[1]!], [min[0]!, max[1]!]]

  const inside: Place[] = [
    ...(size ? [[0, 0], [size[0]!, -size[1]!]] as Place[] : []),
    ...spots.map((spot) => at(spot.x, spot.y)),
    ...estimates.flatMap((estimate) => [at(estimate.x, estimate.y), ...zoneCorners(estimate).map(([x, y]) => at(x!, y!)),
      ...estimate.suspect_desks.map((desk) => at(desk.x, desk.y))]),
  ]
  if (inside.length === 0) return <p>그릴 자리가 없습니다.</p>
  const [left, right] = [Math.min(...inside.map(([x]) => x)), Math.max(...inside.map(([x]) => x))]
  const [top, bottom] = [Math.min(...inside.map(([, y]) => y)), Math.max(...inside.map(([, y]) => y))]
  // 큰 방에서도 글자와 표시의 크기가 같게, 그림 폭의 1/600을 한 단위로 쓴다
  const unit = Math.max(right - left, bottom - top, 1) / 520
  const margin = 40 * unit
  const box = [left - margin, top - margin, right - left + 2 * margin, bottom - top + 2 * margin]
  const ticks = (from: number, to: number) =>
    Array.from({ length: Math.floor(to + 0.001) - Math.ceil(from - 0.001) + 1 }, (_, i) => Math.ceil(from - 0.001) + i)
  const spotBySeq = new Map(spots.map((spot) => [spot.seq, spot]))

  return (
    <figure className="plan">
      <svg viewBox={box.join(' ')} role="img" aria-label="위에서 내려다본 방에 잰 자리와 추정 위치를 그린 그림"
        fontSize={13 * unit} strokeWidth={unit}>
        {size && <rect x={0} y={-size[1]!} width={size[0]!} height={size[1]!} className="floor" />}
        <g className="grid">
          {ticks(left, right).map((x) => (
            <g key={`x${x}`}>
              <line x1={x} x2={x} y1={top} y2={bottom} />
              <text x={x} y={bottom + 18 * unit} textAnchor="middle">{x}</text>
            </g>
          ))}
          {ticks(-bottom, -top).map((y) => (
            <g key={`y${y}`}>
              <line x1={left} x2={right} y1={-y} y2={-y} />
              <text x={left - 9 * unit} y={-y + 4.5 * unit} textAnchor="end">{y}</text>
            </g>
          ))}
          <text x={right} y={bottom + 34 * unit} textAnchor="end">가로(m)</text>
          <text x={left - 9 * unit} y={top - 14 * unit} textAnchor="middle">세로(m)</text>
        </g>
        {size && <rect x={0} y={-size[1]!} width={size[0]!} height={size[1]!} className="wall" strokeWidth={4 * unit} />}

        {outline?.furniture_tops?.map((top, i) => <polygon key={i} points={shape(top.points)} className="furniture" />)}
        {outline?.obstacles?.map((face, i) => (
          <polygon key={i} points={shape(face.points)} className="obstacle" strokeWidth={5 * unit} />
        ))}

        {estimates.map((estimate) => {
          const from = spotBySeq.get(estimate.from_spot)
          const [x, y] = at(estimate.x, estimate.y)
          const [fromX, fromY] = from ? at(from.x, from.y) : [x, y]
          return (
            <g key={estimate.device_id} className="estimate"
              strokeDasharray={estimate.confidence === 'low' ? `${6 * unit} ${4 * unit}` : undefined}>
              <polygon points={shape(zoneCorners(estimate))} className="zone" strokeWidth={1.5 * unit} />
              <line x1={fromX} y1={fromY} x2={x} y2={y} className="sight" strokeWidth={1.5 * unit} />
            </g>
          )
        })}

        {estimates.flatMap((estimate) => estimate.suspect_desks.map((desk, i) => {
          const [x, y] = at(desk.x, desk.y)
          return (
            <g key={`${estimate.device_id}-${i}`} className="desk">
              <title>{`기기 ${estimate.device_id}의 의심 책상 ${i + 1}순위`}</title>
              <rect x={x - 11 * unit} y={y - 9 * unit} width={22 * unit} height={18 * unit} rx={3 * unit}
                strokeWidth={1.5 * unit} />
              <text x={x} y={y + 4.5 * unit} textAnchor="middle">{i + 1}</text>
            </g>
          )
        }))}

        {spots.map((spot) => {
          const [x, y] = at(spot.x, spot.y)
          return (
            <g key={spot.seq} className="spot" transform={`translate(${x} ${y}) scale(${unit})`}>
              <title>{`${spot.seq}번 자리, 높이 ${meters(spot.z - frame.corner[2])}`}</title>
              <path d="M 11 -6 L 20 0 L 11 6 Z" transform={`rotate(${frame.turnDeg - spot.yaw})`} />
              <circle r={11} strokeWidth={2} />
              <text y={4.5} textAnchor="middle" fontSize={13}>{spot.seq}</text>
            </g>
          )
        })}

        {estimates.map((estimate) => {
          const [x, y] = at(estimate.x, estimate.y)
          const toTheLeft = x > (left + right) / 2
          return (
            <g key={estimate.device_id} className="target" transform={`translate(${x} ${y}) scale(${unit})`}>
              <path d="M 0 -9 L 9 0 L 0 9 L -9 0 Z" strokeWidth={2} />
              <text x={toTheLeft ? -15 : 15} y={-10} textAnchor={toTheLeft ? 'end' : 'start'} fontSize={13}>
                {`기기 ${estimate.device_id}, 높이 ${meters(estimate.z - frame.corner[2])}`}
                {estimate.confidence === 'low' && `, ${CONFIDENCE.low}`}
              </text>
            </g>
          )
        })}
      </svg>
      <figcaption>
        <Key className="spot" mark={<><path d="M 17 6 L 23 10 L 17 14 Z" /><circle cx={11} cy={10} r={7} /></>}>
          수신기를 둔 자리와 앞면의 방향
        </Key>
        {estimates.length > 0 && (
          <>
            <Key className="target" mark={<path d="M 12 3 L 19 10 L 12 17 L 5 10 Z" />}>추정 위치</Key>
            {estimates.some((estimate) => estimate.confidence === 'high') && (
              <Key className="estimate" mark={<rect x={2} y={4} width={20} height={12} className="zone" />}>
                의심 구역
              </Key>
            )}
            {estimates.some((estimate) => estimate.confidence === 'low') && (
              <Key className="estimate"
                mark={<rect x={2} y={4} width={20} height={12} className="zone" strokeDasharray="4 3" />}>
                의심 구역(믿기 어려움)
              </Key>
            )}
          </>
        )}
        {estimates.some((estimate) => estimate.suspect_desks.length > 0) && (
          <Key className="desk" mark={<rect x={3} y={3} width={18} height={14} rx={3} />}>의심 책상(숫자는 순위)</Key>
        )}
        {!!outline?.furniture_tops?.length && (
          <Key mark={<rect x={2} y={4} width={20} height={12} className="furniture" />}>가구 윗면</Key>
        )}
        {!!outline?.obstacles?.length && (
          <Key mark={<line x1={2} y1={10} x2={22} y2={10} className="obstacle" strokeWidth={4} />}>가리는 면</Key>
        )}
      </figcaption>
      {size && estimates.length > 0 && (
        <p className="quiet">
          의심 구역은 앱의 좌표축과 나란한 상자입니다. 그래서 벽과 비스듬하거나 벽 밖으로 조금 나갈 수 있습니다.
        </p>
      )}
    </figure>
  )
}

function Key({ className, mark, children }: { className?: string; mark: React.ReactNode; children: string }) {
  return (
    <span>
      <svg width={24} height={20} aria-hidden className={className}>{mark}</svg>
      {children}
    </span>
  )
}
