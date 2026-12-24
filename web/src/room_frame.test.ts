import { describe, expect, test } from 'vitest'
import exam from '../../fake_inspections/exam_one_camera.json'
import failed from '../../fake_inspections/failed_measurements.json'
import lodging from '../../fake_inspections/lodging_one_camera.json'
import { directionInRoom, findRoomFrame, toRoom } from './room_frame'
import type { Outline } from './server_api'

const planesOf = (fake: { outline: unknown }) => (fake.outline as Outline).planes

describe('방의 축 찾기', () => {
  // 가짜 점검을 만들 때 방을 돌리고 옮긴 값
  test.each([
    ['숙소 301호', lodging, 17, [-1.2, -2.1, -1.25]],
    ['시험실 A', exam, 12, [0.4, 0.2, -1.1]],
    ['숙소 302호', failed, -8, [-0.7, -0.9, -1.3]],
  ])('%s', (_, fake, turnDeg, corner) => {
    const frame = findRoomFrame(planesOf(fake), fake.room.size)!
    expect(frame.turnDeg).toBeCloseTo(turnDeg, 1)
    corner.forEach((value, axis) => expect(frame.corner[axis]).toBeCloseTo(value, 2))
  })

  test('방의 모서리는 (0, 0, 0), 맞은편 모서리는 방 크기가 된다', () => {
    const frame = findRoomFrame(planesOf(lodging), lodging.room.size)!
    const first = lodging.spots[0]!
    // 시나리오의 첫 자리는 두 벽에서 0.6 m, 바닥에서 0.95 m다
    const place = toRoom(frame, first.x, first.y, first.z)
    ;[0.6, 0.6, 0.95].forEach((value, axis) => expect(place[axis]).toBeCloseTo(value, 2))
  })

  test('추정 위치를 본 방향이 그림에서도 맞는다', () => {
    const frame = findRoomFrame(planesOf(lodging), lodging.room.size)!
    const estimate = lodging.estimates[0]!
    const spot = lodging.spots.find(({ seq }) => seq === estimate.from_spot)!
    const [fromX, fromY] = toRoom(frame, spot.x, spot.y, spot.z)
    const [x, y] = toRoom(frame, estimate.x, estimate.y, estimate.z)
    const drawn = (Math.atan2(y - fromY, x - fromX) * 180) / Math.PI
    // 수신기가 위치를 1 cm로 반올림하므로 1° 안에서 견준다
    expect(Math.abs(directionInRoom(frame, estimate.azimuth) - drawn)).toBeLessThan(1)
  })

  test('벽 둘과 바닥이 없으면 찾지 못한다', () => {
    const planes = planesOf(lodging)
    expect(findRoomFrame([], lodging.room.size)).toBeNull()
    expect(findRoomFrame(planes.slice(0, 2), lodging.room.size)).toBeNull()
    expect(findRoomFrame(planes.filter((plane) => plane.type === 'wall'), lodging.room.size)).toBeNull()
  })
})
