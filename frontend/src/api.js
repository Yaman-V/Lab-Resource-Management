import axios from 'axios'

// One shared client. All calls go to /api/... (proxied to Spring Boot in dev).
const api = axios.create({ baseURL: '/api', withCredentials: true })

export default api
