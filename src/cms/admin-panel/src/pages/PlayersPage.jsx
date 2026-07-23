import { useState } from 'react'
import { useEffect } from 'react'
import { COLORS, styles } from '../styles'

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

export default function PlayersPage({ players, onViewPlayer, onDeletePlayer }) {
  const [search, setSearch] = useState('')
  const filtered = players.filter(
    (p) => p.name.toLowerCase().includes(search.toLowerCase()) || p.email.toLowerCase().includes(search.toLowerCase()),
  )

  return (
    <div>
     

      <div style={styles.card}>
        <div style={styles.cardHeader}>
          <span style={styles.cardTitle}>Players List</span>
          <div style={{ display: 'flex', gap: '10px' }}>
            <input
              style={styles.searchInput}
              placeholder="Search players..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </div>
        </div>
        <table style={styles.table}>
          <thead>
            <tr>
              {['Player Name', 'Email', 'Level', 'Status', 'Actions'].map((h) => (
                <th key={h} style={styles.th}>{h}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {filtered && filtered.length > 0 ? filtered.map((p) => (
              <tr key={p.id} style={{ cursor: 'default' }}>
                <td style={styles.td}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                    <div
                      style={{
                        width: '30px',
                        height: '30px',
                        borderRadius: '50%',
                        backgroundColor: COLORS.accent + '44',
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'center',
                        fontSize: '12px',
                        fontWeight: '700',
                        color: COLORS.accent,
                      }}
                    >
                      {(p.name || p.username || 'P')[0].toUpperCase()}
                    </div>
                    <span style={{ fontWeight: '500' }}>{p.name || p.username}</span>
                  </div>
                </td>
                <td style={{ ...styles.td, color: COLORS.textSecondary }}>{p.email || 'N/A'}</td>
                <td style={styles.td}>
                  <span style={{ fontWeight: '600', color: COLORS.accent }}>Lv.{p.level || 1}</span>
                </td>
                <td style={styles.td}>
                  <StatusBadge status={p.status || 'active'} />
                </td>
                <td style={styles.td}>
                  <div style={{ display: 'flex', gap: '6px' }}>
                    <button
                      type="button"
                      style={{ ...styles.btn('ghost'), padding: '4px 10px', fontSize: '12px' }}
                      onClick={() => onViewPlayer(p.id)}
                    >
                      View
                    </button>
                    <button
                      type="button"
                      style={{
                        ...styles.btn('ghost'),
                        padding: '4px 10px',
                        fontSize: '12px',
                        color: COLORS.red,
                        borderColor: COLORS.red,
                      }}
                      onClick={() => onDeletePlayer(p.id)}
                    >
                      Delete user
                    </button>
                  </div>
                </td>
              </tr>
            )) : (
              <tr>
                <td colSpan={5} style={{ ...styles.td, textAlign: 'center', color: COLORS.textMuted }}>
                  No players found
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  )
}
