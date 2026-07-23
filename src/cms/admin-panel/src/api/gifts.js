import client from './client'

/**
 * Send gift to another player
 * @param {number} recipientId
 * @param {number} itemId
 * @param {string} message
 * @returns {Promise} gift confirmation
 */
export const sendGift = (recipientId, itemId, message = '') =>
  client.post('/gifts/send', { recipientId, itemId, message })

/**
 * Get sent gifts
 * @returns {Promise} array of sent gifts
 */
export const getSentGifts = () =>
  client.get('/gifts/sent')

/**
 * Get received gifts
 * @returns {Promise} array of received gifts
 */
export const getReceivedGifts = () =>
  client.get('/gifts/received')

/**
 * Accept received gift
 * @param {number} giftId
 * @returns {Promise} acceptance confirmation
 */
export const acceptGift = (giftId) =>
  client.post(`/gifts/${giftId}/accept`)
