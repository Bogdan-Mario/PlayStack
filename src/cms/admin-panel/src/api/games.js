import client from './client'

/**
 * Get all games (paginated)
 * @param {number} page - default 0
 * @param {number} limit - default 20
 * @returns {Promise} { content: [games], totalElements, totalPages }
 */
export const getGames = (page = 0, limit = 20) =>
  client.get('/games', { params: { page, limit } })

/**
 * Create new game (ADMIN only)
 * @param {object} gameData - { name, description, imageUrl, rules }
 * @returns {Promise} created game
 */
export const createGame = (gameData) =>
  client.post('/games', gameData)

/**
 * Get leaderboard
 * @param {number} limit - default 10
 * @returns {Promise} array of top players
 */
export const getLeaderboard = (limit = 10) =>
  client.get('/leaderboard', { params: { limit } })
