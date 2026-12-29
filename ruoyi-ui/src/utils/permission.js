import store from '@/store'

const MANAGEMENT_ROLES = ['admin', 'contest_admin']
const MANAGEMENT_PREFIXES = ['/index', '/contest', '/system', '/tool', '/monitor', '/user']

export function canAccessManagement(path, roles = []) {
  const isManagement = path === '/' || MANAGEMENT_PREFIXES.some(prefix => path === prefix || path.startsWith(prefix + '/'))
  return !isManagement || MANAGEMENT_ROLES.some(role => roles.includes(role))
}

/**
 * 字符权限校验
 * @param {Array} value 校验值
 * @returns {Boolean}
 */
export function checkPermi(value) {
  if (value && value instanceof Array && value.length > 0) {
    const permissions = store.getters && store.getters.permissions
    const permissionDatas = value
    const all_permission = "*:*:*";

    const hasPermission = permissions.some(permission => {
      return all_permission === permission || permissionDatas.includes(permission)
    })

    return hasPermission;

  } else {
    console.error(`need roles! Like checkPermi="['system:user:add','system:user:edit']"`)
    return false
  }
}

/**
 * 角色权限校验
 * @param {Array} value 校验值
 * @returns {Boolean}
 */
export function checkRole(value) {
  if (value && value instanceof Array && value.length > 0) {
    const roles = store.getters && store.getters.roles
    const permissionRoles = value
    const super_admin = "admin";

    const hasRole = roles.some(role => {
      return super_admin === role || permissionRoles.includes(role)
    })

    return hasRole;

  } else {
    console.error(`need roles! Like checkRole="['admin','editor']"`)
    return false
  }
}