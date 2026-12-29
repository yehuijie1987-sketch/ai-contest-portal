jest.mock('@/store', () => ({ getters: { roles: [], permissions: [] } }))

import { canAccessManagement } from '@/utils/permission'

describe('管理端角色路径守卫', () => {
  test('管理员和运营可进入管理端', () => {
    expect(canAccessManagement('/index', ['admin'])).toBe(true)
    expect(canAccessManagement('/contest/project', ['contest_admin'])).toBe(true)
  })

  test('专家和参赛角色被管理端拒绝但可访问门户', () => {
    expect(canAccessManagement('/index', ['expert'])).toBe(false)
    expect(canAccessManagement('/contest/project', ['team'])).toBe(false)
    expect(canAccessManagement('/system/user', ['expert'])).toBe(false)
    expect(canAccessManagement('/portal/review', ['expert'])).toBe(true)
    expect(canAccessManagement('/portal/my-works', ['team'])).toBe(true)
  })
})
