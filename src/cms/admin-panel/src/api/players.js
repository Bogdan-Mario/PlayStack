import client from './client'

/**
 * Get current player profile
 * @returns {Promise} player data
 */
export const getCurrentPlayer = () =>
  client.get('/players/me')

/**
 * Get player by ID
 * @param {number} playerId
 * @returns {Promise} player data
 */
export const getPlayerById = (playerId) =>
  client.get(`/players/${playerId}/profile`)

/**
 * Update current player profile
 * @param {object} data - { displayName, avatarUrl }
 * @returns {Promise} updated player data
 */
export const updateProfile = (data) =>
  client.patch('/players/me', data)

/**
 * Add XP to player
 * @param {number} xp
 * @returns {Promise} updated player data
 */
export const addProgress = (xp) =>
  client.post('/players/me/progress', { xp })

/**
 * Get player inventory (items)
 * @returns {Promise} array of items
 */
export const getInventory = () =>
  client.get('/players/me/inventory')

/**
 * Acquire item to inventory
 * @param {number} itemId
 * @returns {Promise} updated inventory
 */
export const acquireItem = (itemId) =>
  client.post('/players/me/inventory', { itemId })
