import { styles, COLORS } from '../styles'

import { useState, useEffect } from 'react'
import * as gamesAPI from '../api/games'

function badge(color, bg) {
  return {
    display: 'inline-flex',
    alignItems: 'center',
    padding: '3px 10px',
    borderRadius: '999px',
    fontSize: '11px',
    fontWeight: '600',
    color,
    backgroundColor: bg,
    letterSpacing: '0.3px',
  }
}

function StatusBadge({ status }) {
  const map = {
    active: [COLORS.green, COLORS.greenSoft],
    inactive: [COLORS.textMuted, COLORS.border],
    banned: [COLORS.red, COLORS.redSoft],
    live: [COLORS.green, COLORS.greenSoft],
    beta: [COLORS.amber, COLORS.amberSoft],
    staging: [COLORS.blue, COLORS.blueSoft],
  }
  const [color, bg] = map[status] || [COLORS.textMuted, COLORS.border]
  return <span style={badge(color, bg)}>{status}</span>
}

function StatCard({ label, value, change, positive, icon }) {
  return (
    <div style={styles.statCard()}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
        <span style={styles.statLabel}>{label}</span>
        <span style={{ fontSize: '20px' }}>{icon}</span>
      </div>
      <div style={styles.statValue}>{value}</div>
      {change && <div style={styles.statChange(positive)}>{positive ? '▲' : '▼'} {change}</div>}
    </div>
  )
}

export default function GamesPage() {
  const [games, setGames] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    const fetchGames = async () => {
      try {
        setLoading(true)
        const response = await gamesAPI.getGames(0, 50)
        const gamesData = Array.isArray(response.data)
          ? response.data
          : (response.data?.content || [])
        setGames(Array.isArray(gamesData) ? gamesData : [])
      } catch (err) {
        console.error('Failed to load games:', err)
        setError('Failed to load games')
        setGames([])
      } finally {
        setLoading(false)
      }
    }

    fetchGames()
  }, [])

  const handleDeleteGame = (id) => {
    setGames((prev) => prev.filter((g) => g.id !== id))
  }

  const totalPlayers = games.reduce((sum, g) => sum + (g.players || 0), 0)
  const avgRating = games.length > 0
    ? (games.reduce((sum, g) => sum + (g.rating || 0), 0) / games.length).toFixed(1)
    : 0

  return (
    <div>
      <div style={styles.statGrid}>
        <StatCard label="Total Games" value={games.length.toString()} icon="🎲" />
        <StatCard label="Live Games" value={games.filter(g => g.status === 'live').length.toString()} change="active" positive icon="🟢" />
        <StatCard label="Total Players" value={(totalPlayers / 1000).toFixed(1) + 'K'} change="joined" positive icon="👾" />
        <StatCard label="Avg. Rating" value={avgRating + '★'} change="quality" positive icon="⭐" />
      </div>

      {error && (
        <div style={{ ...styles.card, background: '#7f1d1d', border: '1px solid #991b1b', marginBottom: '20px' }}>
          <div style={{ color: '#fca5a5' }}>{error}</div>
        </div>
      )}

      <div style={styles.card}>
        <div style={styles.cardHeader}>
          <span style={styles.cardTitle}>Game releases</span>
          <button style={styles.btn('primary')}>+ New release</button>
        </div>

        {loading ? (
          <div style={{ padding: '24px', textAlign: 'center', color: COLORS.textMuted }}>
            Loading games...
          </div>
        ) : games.length === 0 ? (
          <div style={{ padding: '24px', textAlign: 'center', color: COLORS.textMuted }}>
            No games found
          </div>
        ) : (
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
                  <div style={{ fontSize: '11px', color: COLORS.textMuted, fontFamily: 'monospace' }}>ID: {g.id}</div>
                </td>
                <td style={styles.td}>
                  <code
                    style={{
                      backgroundColor: COLORS.bg,
                      border: `1px solid ${COLORS.border}`,
                      padding: '2px 8px',
                      borderRadius: '4px',
                      fontSize: '12px',
                      color: COLORS.accent,
                      fontFamily: 'monospace',
                    }}
                  >
                    {g.version || 'v1.0.0'}
                  </code>
                </td>
                <td style={styles.td}>
                  <StatusBadge status={g.status || 'live'} />
                </td>
                <td style={styles.td}>{(g.players || 0).toLocaleString()}</td>
                <td style={styles.td}>
                  {g.rating && g.rating > 0 ? (
                    <span style={{ color: COLORS.amber, fontWeight: '600' }}>★ {g.rating.toFixed(1)}</span>
                  ) : (
                    <span style={{ color: COLORS.textMuted }}>—</span>
                  )}
                </td>
                <td style={{ ...styles.td, color: COLORS.textMuted, fontSize: '12px' }}>{g.updated}</td>
                <td style={styles.td}>
                  <div style={{ display: 'flex', gap: '6px' }}>
                    <button style={{ ...styles.btn('ghost'), padding: '4px 10px', fontSize: '12px' }}>Manage</button>
                    <button style={{ ...styles.btn('ghost'), padding: '4px 10px', fontSize: '12px' }}>Rollback</button>
                    <button style={{ ...styles.btn('ghost'), padding: '4px 10px', fontSize: '12px', color: COLORS.red }} onClick={() => handleDeleteGame(g.id)}>Delete</button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
        )}
      </div>

      <div style={styles.card}>
        <div style={styles.cardHeader}>
          <span style={styles.cardTitle}>Deployment pipeline</span>
        </div>
        <div style={{ padding: '24px' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '0' }}>
            {[
              { label: 'Dev', status: 'done', icon: '💻' },
              { label: 'QA Testing', status: 'done', icon: '🧪' },
              { label: 'Staging', status: 'active', icon: '🚀' },
              { label: 'Production', status: 'pending', icon: '🌐' },
            ].map((step, i) => (
              <div key={step.label} style={{ display: 'flex', alignItems: 'center', flex: 1 }}>
                <div style={{ textAlign: 'center', flex: 1 }}>
                  <div
                    style={{
                      width: '44px',
                      height: '44px',
                      borderRadius: '50%',
                      margin: '0 auto 8px',
                      backgroundColor:
                        step.status === 'done' ? COLORS.greenSoft : step.status === 'active' ? COLORS.accentSoft : COLORS.border,
                      border: `2px solid ${step.status === 'done' ? COLORS.green : step.status === 'active' ? COLORS.accent : COLORS.border}`,
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'center',
                      fontSize: '18px',
                    }}
                  >
                    {step.icon}
                  </div>
                  <div style={{ fontSize: '12px', fontWeight: '600', color: step.status === 'pending' ? COLORS.textMuted : COLORS.textPrimary }}>
                    {step.label}
                  </div>
                </div>
                {i < 3 && (
                  <div
                    style={{
                      height: '2px',
                      flex: 0.5,
                      backgroundColor: i < 2 ? COLORS.green : COLORS.border,
                      margin: '0 4px',
                      marginBottom: '24px',
                    }}
                  />
                )}
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  )
}
