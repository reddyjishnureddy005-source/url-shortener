import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
})

export async function shortenUrl(originalUrl, customAlias) {
  const payload = { originalUrl }
  if (customAlias) {
    payload.customAlias = customAlias
  }
  const { data } = await api.post('/v1/shorten', payload)
  return data
}

export async function getAllShortened() {
  const { data } = await api.get('/v1/urls')
  return data
}

export async function deleteShortened(shortCode) {
  await api.delete(`/v1/urls/${encodeURIComponent(shortCode)}`)
}

export async function getStats(shortCode) {
  const { data } = await api.get(`/v1/stats/${shortCode}`)
  return data
}

export default api
