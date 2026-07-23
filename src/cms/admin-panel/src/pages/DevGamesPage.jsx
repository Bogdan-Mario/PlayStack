import { useState } from 'react'
import { styles, COLORS } from '../styles'

const initial = [
  { id: 'G001', name: 'Abyssal Rift', version: '3.4.1', status: 'live', players: 12480, rating: 4.7, updated: '2025-06-10' },
  { id: 'G002', name: 'Neon Blitz', version: '1.2.0', status: 'beta', players: 3200, rating: 4.2, updated: '2025-06-14' },
  { id: 'G003', name: 'Void Protocol', version: '2.0.0-rc', status: 'staging', players: 0, rating: null, updated: '2025-06-15' },
]

export default function DevGamesPage() {
  const [games, setGames] = useState(initial)

  const handleAdd = () => {
    const id = `G${String(Math.floor(Math.random() * 900) + 100)}`
    const newGame = { id, name: `New Game ${id}`, version: '0.1.0', status: 'beta', players: 0, rating: null, updated: new Date().toISOString().slice(0, 10) }
    setGames((s) => [newGame, ...s])
  }

  const handleUpdate = (id) => {
    setGames((s) => s.map((g) => (g.id === id ? { ...g, version: incrementVersion(g.version), updated: new Date().toISOString().slice(0, 10) } : g)))
  }

  const handleDelete = (id) => {
    setGames((s) => s.filter((g) => g.id !== id))
  }

  const incrementVersion = (v) => {
    // naive semver bump for demo
    const parts = v.split('.').map((p) => parseInt(p.replace(/[^0-9]/g, ''), 10) || 0)
    parts[2] = (parts[2] || 0) + 1
    return parts.join('.')
  }

  return (
    <div>
      <div style={styles.card}>
        <div style={styles.cardHeader}>
          <span style={styles.cardTitle}>Games & Versions (Dev)</span>
          <button type="button" style={styles.btn('primary')} onClick={handleAdd}>+ Add Game</button>
        </div>
        <table style={styles.table}>
          <thead>
            <tr>
              {['Game', 'Version', 'Status', 'Players', 'Rating', 'Last Update', 'Actions'].map((h) => (
                <th key={h} style={styles.th}>{h}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {games.map((g) => (
              <tr key={g.id}>
                <td style={styles.td}>
                  <div style={{ fontWeight: '600' }}>{g.name}</div>
                  <div style={{ fontSize: '11px', color: COLORS.textMuted, fontFamily: 'monospace' }}>{g.id}</div>
                </td>
                <td style={styles.td}><code style={{ backgroundColor: COLORS.bg, border: `1px solid ${COLORS.border}`, padding: '2px 8px', borderRadius: '4px', fontSize: '12px', color: COLORS.accent }}>{g.version}</code></td>
                <td style={styles.td}><span style={{ padding: '3px 8px' }}>{g.status}</span></td>
                <td style={styles.td}>{g.players.toLocaleString()}</td>
                <td style={styles.td}>{g.rating ? `★ ${g.rating}` : '—'}</td>
                <td style={{ ...styles.td, color: COLORS.textMuted, fontSize: '12px' }}>{g.updated}</td>
                <td style={styles.td}>
                  <div style={{ display: 'flex', gap: '6px' }}>
                    <button type="button" style={{ ...styles.btn('ghost') }} onClick={() => handleUpdate(g.id)}>Update</button>
                    <button type="button" style={{ ...styles.btn('ghost'), color: COLORS.red }} onClick={() => handleDelete(g.id)}>Delete</button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}
