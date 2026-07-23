import axios from 'axios'

const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080/v1'

const client = axios.create({
  baseURL: API_URL,
  headers: {
    'Content-Type': 'application/json',
    // ngrok (plan free) returneaza o pagina HTML de avertisment la request-urile
    // din browser; acest header o sare, ca sa primim mereu JSON-ul API-ului.
    'ngrok-skip-browser-warning': 'true'
  }
})

// Interceptor pentru JWT în fiecare request
client.interceptors.request.use((config) => {
  const token = localStorage.getItem('authToken')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
}, (error) => {
  return Promise.reject(error)
})

// Interceptor pentru erori (ex: token expirat)
// Nu redirecta pe 401 daca suntem chiar pe endpoint-ul de auth (login esuat)
client.interceptors.response.use(
  (response) => response,
  (error) => {
    const isAuthCall = error.config?.url?.includes('/auth/')
    if (error.response?.status === 401 && !isAuthCall) {
      localStorage.removeItem('authToken')
      localStorage.removeItem('currentUser')
      window.location.href = '/'
    }
    return Promise.reject(error)
  }
)

export default client
