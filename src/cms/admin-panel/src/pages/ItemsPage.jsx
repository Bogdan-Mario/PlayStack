import { useState } from 'react'
import { styles, COLORS } from '../styles'

const initialGifts = [
  { id: 'IT001', name: 'Void Sword', type: 'Weapon', rarity: 'Legendary', distributed: 42, value: 500 },
  { id: 'IT002', name: 'Storm Shield', type: 'Armor', rarity: 'Epic', distributed: 128, value: 250 },
  { id: 'IT003', name: 'Neon Pack', type: 'Bundle', rarity: 'Rare', distributed: 890, value: 80 },
  { id: 'IT004', name: 'XP Booster x2', type: 'Consumable', rarity: 'Common', distributed: 3200, value: 20 },
]

const leaderboard = [
  { rank: 1, name: 'GhostPulse', score: 98450, wins: 312, level: 88, badge: '🏆' },
  { rank: 2, name: 'VoidCrafter', score: 87200, wins: 278, level: 78, badge: '🥈' },
  { rank: 3, name: 'LunaX', score: 76600, wins: 241, level: 55, badge: '🥉' },
  { rank: 4, name: 'ShadowByte', score: 64100, wins: 198, level: 42, badge: '' },
  { rank: 5, name: 'NeonRift', score: 51300, wins: 167, level: 31, badge: '' },
]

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

function RarityBadge({ rarity }) {
  const map = {
    Legendary: [COLORS.amber, COLORS.amberSoft],
    Epic: ['#a78bfa', '#a78bfa22'],
    Rare: [COLORS.blue, COLORS.blueSoft],
    Common: [COLORS.textSecondary, COLORS.border],
  }
  const [color, bg] = map[rarity] || [COLORS.textSecondary, COLORS.border]
  return <span style={badge(color, bg)}>{rarity}</span>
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

export default function ItemsPage() {
  const [gifts, setGifts] = useState(initialGifts)
  const [showAddModal, setShowAddModal] = useState(false)
  const [newItem, setNewItem] = useState({ name: '', type: '', rarity: 'Common', value: 0 })

  const handleAddItem = () => {
    if (newItem.name && newItem.type) {
      const id = `IT${String(gifts.length + 1).padStart(3, '0')}`
      setGifts((prev) => [...prev, { id, ...newItem, distributed: 0 }])
      setNewItem({ name: '', type: '', rarity: 'Common', value: 0 })
      setShowAddModal(false)
    }
  }

  const handleDeleteItem = (id) => {
    setGifts((prev) => prev.filter((g) => g.id !== id))
  }

  return (
    <div>
      <div style={styles.statGrid}>
        <StatCard label="Total Items" value={gifts.length.toString()} change="24 new this week" positive icon="⚔️" />
        <StatCard label="Gifts Sent" value="4,260" change="this month" positive icon="🎁" />
        <StatCard label="Legendary Items" value={gifts.filter(g => g.rarity === 'Legendary').length.toString()} icon="✨" />
        <StatCard label="Leaderboard Players" value="200" icon="🏆" />
      </div>

      <div style={styles.twoCol}>
        <div style={styles.card}>
          <div style={styles.cardHeader}>
            <span style={styles.cardTitle}>Item catalog</span>
            <button style={styles.btn('primary')} onClick={() => setShowAddModal(true)}>+ Add item</button>
          </div>
          {showAddModal && (
            <div style={{ padding: '20px', borderBottom: `1px solid ${COLORS.border}`, backgroundColor: COLORS.accentSoft }}>
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px', marginBottom: '12px' }}>
                <div>
                  <div style={{ fontSize: '12px', color: COLORS.textSecondary, marginBottom: '6px', fontWeight: '500' }}>Item Name</div>
                  <input
                    type="text"
                    placeholder="e.g., Void Sword"
                    value={newItem.name}
                    onChange={(e) => setNewItem({ ...newItem, name: e.target.value })}
                    style={{ ...styles.searchInput, width: '100%', boxSizing: 'border-box', backgroundColor: COLORS.bg }}
                  />
                </div>
                <div>
                  <div style={{ fontSize: '12px', color: COLORS.textSecondary, marginBottom: '6px', fontWeight: '500' }}>Type</div>
                  <input
                    type="text"
                    placeholder="e.g., Weapon"
                    value={newItem.type}
                    onChange={(e) => setNewItem({ ...newItem, type: e.target.value })}
                    style={{ ...styles.searchInput, width: '100%', boxSizing: 'border-box', backgroundColor: COLORS.bg }}
                  />
                </div>
                <div>
                  <div style={{ fontSize: '12px', color: COLORS.textSecondary, marginBottom: '6px', fontWeight: '500' }}>Rarity</div>
                  <select
                    value={newItem.rarity}
                    onChange={(e) => setNewItem({ ...newItem, rarity: e.target.value })}
                    style={{ ...styles.searchInput, width: '100%', boxSizing: 'border-box', backgroundColor: COLORS.bg }}
                  >
                    <option>Legendary</option>
                    <option>Epic</option>
                    <option>Rare</option>
                    <option>Common</option>
                  </select>
                </div>
                <div>
                  <div style={{ fontSize: '12px', color: COLORS.textSecondary, marginBottom: '6px', fontWeight: '500' }}>Value (pts)</div>
                  <input
                    type="number"
                    placeholder="0"
                    value={newItem.value}
                    onChange={(e) => setNewItem({ ...newItem, value: parseInt(e.target.value) || 0 })}
                    style={{ ...styles.searchInput, width: '100%', boxSizing: 'border-box', backgroundColor: COLORS.bg }}
                  />
                </div>
              </div>
              <div style={{ display: 'flex', gap: '8px', justifyContent: 'flex-end' }}>
                <button type="button" style={{ ...styles.btn('ghost'), padding: '8px 14px' }} onClick={() => setShowAddModal(false)}>Cancel</button>
                <button type="button" style={{ ...styles.btn('primary'), padding: '8px 14px' }} onClick={handleAddItem}>Add Item</button>
              </div>
            </div>
          )}
          <table style={styles.table}>
            <thead>
              <tr>
                {['Item', 'Type', 'Rarity', 'Gifted', 'Value', 'Actions'].map((h) => (
                  <th key={h} style={styles.th}>{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {gifts.map((g) => (
                <tr key={g.id}>
                  <td style={styles.td}>
                    <div style={{ fontWeight: '600' }}>{g.name}</div>
                    <div style={{ fontSize: '11px', color: COLORS.textMuted, fontFamily: 'monospace' }}>{g.id}</div>
                  </td>
                  <td style={{ ...styles.td, color: COLORS.textSecondary }}>{g.type}</td>
                  <td style={styles.td}><RarityBadge rarity={g.rarity} /></td>
                  <td style={styles.td}>{g.distributed.toLocaleString()}</td>
                  <td style={{ ...styles.td, color: COLORS.accent, fontWeight: '600' }}>{g.value} pts</td>
                  <td style={styles.td}>
                    <button
                      type="button"
                      style={{ ...styles.btn('ghost'), padding: '4px 10px', fontSize: '12px', color: COLORS.red }}
                      onClick={() => handleDeleteItem(g.id)}
                    >
                      Delete
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        <div style={styles.card}>
          <div style={styles.cardHeader}>
            <span style={styles.cardTitle}>Send a gift</span>
          </div>
          <div style={{ padding: '20px', display: 'flex', flexDirection: 'column', gap: '14px' }}>
            {[
              { label: 'Player', placeholder: 'Search player...', type: 'text' },
              { label: 'Item', placeholder: 'Select item...', type: 'text' },
              { label: 'Quantity', placeholder: '1', type: 'number' },
              { label: 'Message', placeholder: 'Optional note...', type: 'text' },
            ].map((field) => (
              <div key={field.label}>
                <div style={{ fontSize: '12px', color: COLORS.textSecondary, marginBottom: '6px', fontWeight: '500' }}>{field.label}</div>
                <input
                  type={field.type}
                  placeholder={field.placeholder}
                  style={{
                    ...styles.searchInput,
                    width: '100%',
                    boxSizing: 'border-box',
                    backgroundColor: COLORS.bg,
                  }}
                />
              </div>
            ))}
            <button style={{ ...styles.btn('primary'), width: '100%', padding: '10px', marginTop: '4px' }}>
              Send Gift 🎁
            </button>
          </div>
        </div>
      </div>

      <div style={styles.card}>
        <div style={styles.cardHeader}>
          <span style={styles.cardTitle}>Global leaderboard</span>
        </div>
        <table style={styles.table}>
          <thead>
            <tr>
              {['Rank', 'Player', 'Score', 'Wins', 'Level'].map((h) => (
                <th key={h} style={styles.th}>{h}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {leaderboard.map((p) => (
              <tr
                key={p.rank}
                style={{
                  backgroundColor: p.rank <= 3 ? `${COLORS.accent}08` : 'transparent',
                }}
              >
                <td style={styles.td}>
                  <span style={{ fontSize: '18px' }}>{p.badge || `#${p.rank}`}</span>
                </td>
                <td style={styles.td}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                    <div
                      style={{
                        width: '30px',
                        height: '30px',
                        borderRadius: '50%',
                        backgroundColor: p.rank === 1 ? COLORS.amberSoft : COLORS.accentSoft,
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'center',
                        fontSize: '12px',
                        fontWeight: '700',
                        color: p.rank === 1 ? COLORS.amber : COLORS.accent,
                      }}
                    >
                      {p.name[0]}
                    </div>
                    <span style={{ fontWeight: p.rank <= 3 ? '700' : '400' }}>{p.name}</span>
                  </div>
                </td>
                <td style={{ ...styles.td, fontWeight: '600', color: p.rank === 1 ? COLORS.amber : COLORS.textPrimary }}>
                  {p.score.toLocaleString()}
                </td>
                <td style={{ ...styles.td, color: COLORS.green, fontWeight: '600' }}>{p.wins}</td>
                <td style={styles.td}>
                  <span style={badge(COLORS.accent, COLORS.accentSoft)}>Lv.{p.level}</span>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}
