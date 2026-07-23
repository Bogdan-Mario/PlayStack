import { useState } from 'react'
import { styles, COLORS } from '../styles'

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

function ProgressBar({ pct, color }) {
  return (
    <div style={styles.progressBar()}>
      <div style={styles.progressFill(pct, color)} />
    </div>
  )
}

export default function ProfilePage({ player, showLeaderboard = false, leaderboard = [], hideEditButton = false, onPlayerUpdate = null }) {
  const [showEditModal, setShowEditModal] = useState(false)
  const [editedPlayer, setEditedPlayer] = useState(player ? { name: player.name, avatar: player.name[0] } : {})

  const handleEditSave = () => {
    if (editedPlayer.name && onPlayerUpdate) {
      onPlayerUpdate({ ...player, name: editedPlayer.name })
      setShowEditModal(false)
    } else if (editedPlayer.name) {
      setShowEditModal(false)
    }
  }

  const stats = [
    { label: 'Total XP', value: '64,100', color: COLORS.accent },
    { label: 'Wins', value: '198', color: COLORS.green },
    { label: 'Hours Played', value: '820h', color: COLORS.blue },
    { label: 'Win Rate', value: '61%', color: COLORS.amber },
  ]

  const achievements = [
    { name: 'First Blood', desc: 'First kill in PvP', unlocked: true },
    { name: 'Century Club', desc: '100 wins', unlocked: true },
    { name: 'Speed Demon', desc: 'Finish match in under 5 min', unlocked: true },
    { name: 'Legendary Loot', desc: 'Obtain a legendary item', unlocked: false },
    { name: 'Untouchable', desc: 'Win without taking damage', unlocked: false },
  ]

  if (!player) {
    return (
      <div style={styles.card}>
        <div style={styles.cardHeader}>
          <span style={styles.cardTitle}>Player profile</span>
        </div>
        <div style={{ padding: '24px', color: COLORS.textSecondary }}>
          Select a player from the admin list to view their profile.
        </div>
      </div>
    )
  }

  const sortedLeaderboard = showLeaderboard
    ? [...leaderboard].sort((a, b) => b.level - a.level).slice(0, 8)
    : []

  return (
    <div>
      <div style={styles.card}>
        <div style={styles.profileHeader}>
          <div style={styles.bigAvatar}>{player.name[0]}</div>
          <div style={{ flex: 1 }}>
            <div style={{ fontSize: '20px', fontWeight: '700', marginBottom: '4px' }}>{player.name}</div>
            <div style={{ color: COLORS.textSecondary, fontSize: '13px', marginBottom: '10px' }}>
              {player.email} · {player.platform} · Joined {player.joined}
            </div>
            <div style={{ display: 'flex', gap: '8px' }}>
              <StatusBadge status={player.status} />
              <span style={badge(COLORS.accent, COLORS.accentSoft)}>Level {player.level}</span>
            </div>
          </div>
          {!hideEditButton && (
            <button style={styles.btn('primary')} onClick={() => { setEditedPlayer({ name: player.name, avatar: player.name[0] }); setShowEditModal(true); }}>Edit Profile</button>
          )}
        </div>

        {showEditModal && (
          <div style={{ padding: '20px', borderTop: `1px solid ${COLORS.border}`, backgroundColor: COLORS.accentSoft }}>
            <div style={{ marginBottom: '16px' }}>
              <div style={{ fontSize: '12px', color: COLORS.textSecondary, marginBottom: '6px', fontWeight: '500' }}>Player Name</div>
              <input
                type="text"
                value={editedPlayer.name || ''}
                onChange={(e) => setEditedPlayer({ ...editedPlayer, name: e.target.value })}
                style={{ ...styles.searchInput, width: '100%', boxSizing: 'border-box', backgroundColor: COLORS.bg }}
              />
            </div>
            <div style={{ marginBottom: '16px' }}>
              <div style={{ fontSize: '12px', color: COLORS.textSecondary, marginBottom: '6px', fontWeight: '500' }}>Avatar (single character)</div>
              <input
                type="text"
                maxLength="1"
                value={editedPlayer.avatar || ''}
                onChange={(e) => setEditedPlayer({ ...editedPlayer, avatar: e.target.value.toUpperCase() })}
                style={{ ...styles.searchInput, width: '100px', boxSizing: 'border-box', backgroundColor: COLORS.bg }}
              />
            </div>
            <div style={{ display: 'flex', gap: '8px', justifyContent: 'flex-end' }}>
              <button type="button" style={{ ...styles.btn('ghost'), padding: '8px 14px' }} onClick={() => setShowEditModal(false)}>Cancel</button>
              <button type="button" style={{ ...styles.btn('primary'), padding: '8px 14px' }} onClick={handleEditSave}>Save Changes</button>
            </div>
          </div>
        )}

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4,1fr)', gap: '0' }}>
          {stats.map((s, i) => (
            <div
              key={s.label}
              style={{
                padding: '20px',
                borderRight: i < 3 ? `1px solid ${COLORS.border}` : 'none',
                borderBottom: `1px solid ${COLORS.border}`,
              }}
            >
              <div style={styles.statLabel}>{s.label}</div>
              <div style={{ fontSize: '22px', fontWeight: '700', color: s.color, marginTop: '6px' }}>{s.value}</div>
            </div>
          ))}
        </div>
      </div>

      <div style={styles.twoCol}>
        <div style={styles.card}>
          <div style={styles.cardHeader}>
            <span style={styles.cardTitle}>Level Progress</span>
          </div>
          <div style={{ padding: '20px' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '8px' }}>
              <span style={{ fontSize: '13px', color: COLORS.textSecondary }}>Level {player.level} → {player.level + 1}</span>
              <span style={{ fontSize: '13px', fontWeight: '600', color: COLORS.accent }}>64%</span>
            </div>
            <ProgressBar pct={64} color={COLORS.accent} />
            <div style={{ fontSize: '12px', color: COLORS.textMuted, marginTop: '8px' }}>6,400 / 10,000 XP</div>

            <div style={{ marginTop: '20px' }}>
              {[
                { label: 'Combat', pct: 80, color: COLORS.red },
                { label: 'Exploration', pct: 55, color: COLORS.blue },
                { label: 'Crafting', pct: 30, color: COLORS.amber },
                { label: 'Social', pct: 70, color: COLORS.green },
              ].map((s) => (
                <div key={s.label} style={{ marginBottom: '14px' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '6px' }}>
                    <span style={{ fontSize: '13px', color: COLORS.textSecondary }}>{s.label}</span>
                    <span style={{ fontSize: '12px', color: COLORS.textMuted }}>{s.pct}%</span>
                  </div>
                  <ProgressBar pct={s.pct} color={s.color} />
                </div>
              ))}
            </div>
          </div>
        </div>

        <div style={styles.card}>
          <div style={styles.cardHeader}>
            <span style={styles.cardTitle}>Achievements</span>
          </div>
          <div style={{ padding: '0' }}>
            {achievements.map((a, i) => (
              <div
                key={a.name}
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  gap: '14px',
                  padding: '14px 20px',
                  borderBottom: i < achievements.length - 1 ? `1px solid ${COLORS.border}` : 'none',
                  opacity: a.unlocked ? 1 : 0.45,
                }}
              >
                <div
                  style={{
                    width: '36px',
                    height: '36px',
                    borderRadius: '8px',
                    backgroundColor: a.unlocked ? COLORS.accentSoft : COLORS.border,
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center',
                    fontSize: '18px',
                    flexShrink: 0,
                  }}
                >
                  {a.unlocked ? '🏅' : '🔒'}
                </div>
                <div>
                  <div style={{ fontSize: '13px', fontWeight: '600' }}>{a.name}</div>
                  <div style={{ fontSize: '12px', color: COLORS.textMuted }}>{a.desc}</div>
                </div>
                {a.unlocked && (
                  <span style={{ ...badge(COLORS.green, COLORS.greenSoft), marginLeft: 'auto' }}>Unlocked</span>
                )}
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  )
}
