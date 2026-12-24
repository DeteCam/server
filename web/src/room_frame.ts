import type { Outline } from './server_api'

/**
 * 방의 축. 폰의 좌표는 AR을 켠 곳에서 시작하고 벽과 비스듬할 수 있어, 그대로 그리면 방이 기울어 보인다.
 * 방의 x는 첫 벽에서 멀어지는 쪽, y는 그 벽을 따라가는 쪽, z는 위쪽이고 바닥 모서리가 (0, 0, 0)이다.
 * 찾는 방법은 수신기의 daemon/detecam/room_frame.py와 같다. 그리는 데만 쓰고 서버의 값은 바꾸지 않는다.
 */
export interface RoomFrame {
  turnDeg: number
  corner: [number, number, number]
}

const STRAIGHT_DEG = 10 // 다른 벽과 이보다 더 비뚤어진 벽은 방의 벽으로 보지 않는다
const radians = (degrees: number) => (degrees * Math.PI) / 180

export function toRoom(frame: RoomFrame, x: number, y: number, z: number): [number, number, number] {
  const cos = Math.cos(radians(frame.turnDeg))
  const sin = Math.sin(radians(frame.turnDeg))
  const dx = x - frame.corner[0]
  const dy = y - frame.corner[1]
  return [dx * cos + dy * sin, -dx * sin + dy * cos, z - frame.corner[2]]
}

/** 앱의 좌표로 적은 수평 방향을 방의 x축에서 잰 각도(-180° ~ 180°)로 바꾼다. */
export const directionInRoom = (frame: RoomFrame, degrees: number) => modulo(degrees - frame.turnDeg + 180, 360) - 180

/** 벽 둘(서로 직각)과 바닥이나 천장이 없으면 null. */
export function findRoomFrame(planes: Outline['planes'], size: number[]): RoomFrame | null {
  const [width = 0, length = 0, height = 0] = size
  const walls = planes.filter((plane) => plane.type === 'wall').map(({ point, normal }) => ({
    point: point as [number, number, number],
    direction: (Math.atan2(normal[1]!, normal[0]!) * 180) / Math.PI,
  }))
  const first = walls[0]
  if (!first) return null

  // 첫 벽의 방향을, 나란하거나 직각인 다른 벽들로 다듬는다
  const off = walls.map((wall) => modulo(wall.direction - first.direction + 45, 90) - 45)
  const straight = off.filter((degrees) => Math.abs(degrees) <= STRAIGHT_DEG)
  const turnDeg = first.direction + straight.reduce((sum, degrees) => sum + degrees, 0) / straight.length

  const lowSide = (axisDeg: number, extent: number) => {
    const along = ([x, y]: number[]) => x! * Math.cos(radians(axisDeg)) + y! * Math.sin(radians(axisDeg))
    const facing = (deg: number) => walls
      .filter((wall) => Math.abs(modulo(wall.direction - deg + 180, 360) - 180) <= STRAIGHT_DEG)
      .map((wall) => along(wall.point))
    const low = facing(axisDeg)
    const high = facing(axisDeg + 180)
    if (low.length && high.length) return (Math.min(...low) + Math.max(...high) - extent) / 2
    if (low.length) return Math.min(...low)
    return high.length ? Math.max(...high) - extent : null
  }
  const x0 = lowSide(turnDeg, width)
  const y0 = lowSide(turnDeg + 90, length)

  const heights = (type: string) => planes.filter((plane) => plane.type === type).map((plane) => plane.point[2]!)
  const floors = heights('floor')
  const ceilings = heights('ceiling')
  if (x0 === null || y0 === null || !(floors.length || ceilings.length)) return null
  const z0 = floors.length ? Math.min(...floors) : Math.max(...ceilings) - height

  const cos = Math.cos(radians(turnDeg))
  const sin = Math.sin(radians(turnDeg))
  return { turnDeg, corner: [x0 * cos - y0 * sin, x0 * sin + y0 * cos, z0] }
}

const modulo = (value: number, by: number) => ((value % by) + by) % by
