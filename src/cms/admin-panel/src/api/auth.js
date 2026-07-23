import client from './client'

/**
 * Register new user
 * @param {string} username
 * @param {string} password
 * @param {string} email
 * @returns {Promise} { token, playerId, username }
 */
export const register = (username, password, email) =>
  client.post('/auth/register', { username, password, email })

/**
 * Login user
 * @param {string} username
 * @param {string} password
 * @returns {Promise} { token, playerId, username }
 */
export const login = (username, password) =>
  client.post('/auth/login', { username, password })

/**
 * Logout (frontend only)
 */
export const logout = () => {
  localStorage.removeItem('authToken')
  localStorage.removeItem('currentUser')
}
