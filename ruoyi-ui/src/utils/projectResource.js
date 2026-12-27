const LOCAL_PATH = '/profile/upload/'
const LOCAL_URL = /^https?:\/\/[^/]+\/profile\/upload\//

export function isLocalProjectResource(url) {
  return typeof url === 'string' && (url.startsWith(LOCAL_PATH) || LOCAL_URL.test(url))
}

export function projectResourceUrl(projectId, type) {
  return `${process.env.VUE_APP_BASE_API}/portal/works/${projectId}/resource/${type}`
}

export function materialResourceUrl(projectId, materialId) {
  return `${process.env.VUE_APP_BASE_API}/portal/works/${projectId}/material/${materialId}/resource`
}
