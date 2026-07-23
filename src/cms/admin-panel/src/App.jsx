import { useState } from 'react'
import { useEffect } from 'react'
import { Routes, Route, Navigate, useLocation, useNavigate, useParams } from 'react-router-dom'
import * as authAPI from './api/auth'
import './App.css'
import { styles, navItems } from './styles'
import PlayersPage from './pages/PlayersPage'
import ProfilePage from './pages/ProfilePage'
import GamesPage from './pages/GamesPage'
import ItemsPage from './pages/ItemsPage'
import SettingsPage from './pages/SettingsPage'
import DevGamesPage from './pages/DevGamesPage'
import LoginPage from './pages/LoginPage'

const initialPlayers = [
  { id: 'P001', name: 'ShadowByte', email: 'shadow@mail.com', level: 42, status: 'active', joined: '2024-01-12', platform: 'PC', banned: false },
  { id: 'P002', name: 'NeonRift', email: 'neon@mail.com', level: 31, status: 'active', joined: '2024-02-08', platform: 'PS5', banned: false },
  { id: 'P003', name: 'VoidCrafter', email: 'void@mail.com', level: 78, status: 'inactive', joined: '2023-11-03', platform: 'PC', banned: false },
  { id: 'P004', name: 'StormViper', email: 'storm@mail.com', level: 15, status: 'banned', joined: '2024-03-21', platform: 'Xbox', banned: true },
  { id: 'P005', name: 'LunaX', email: 'luna@mail.com', level: 55, status: 'active', joined: '2023-09-17', platform: 'PC', banned: false },
  { id: 'P006', name: 'GhostPulse', email: 'ghost@mail.com', level: 88, status: 'active', joined: '2023-07-05', platform: 'PS5', banned: false },
]

const initialUser = {
  id: 'P001',
  name: 'ShadowByte',
  email: 'shadow@mail.com',
  level: 42,
  status: 'active',
  joined: '2024-01-12',
  platform: 'PC',
}

function AdminLayout({ children, title, currentPlayerId, onLogout }) {
  const navigate = useNavigate()
  const location = useLocation()
  const path = location.pathname
  const activePage = path.startsWith('/admin/profile')
    ? 'profile'
    : path.startsWith('/admin/games')
    ? 'games'
    : path.startsWith('/admin/items')
    ? 'items'
    : path === '/admin/settings'
    ? 'settings'
    : path === '/admin'
    ? 'players'
    : null

  return (
    <div style={styles.layout}>
      <aside style={styles.sidebar}>
        <div style={styles.logo}>
          <div style={styles.logoIcon}>G</div>
          <div>
            <div style={styles.logoText}>GameAdmin</div>
            <div style={styles.logoSub}>v2.4.1 · Production</div>
          </div>
        </div>

        <nav style={styles.nav}>
          <div style={styles.navLabel}>Management</div>
          {navItems.map((item) => (
            <button
              key={item.id}
              type="button"
              style={styles.navItem(activePage === item.id)}
              onClick={() => {
                if (item.id === 'players') {
                  navigate('/admin')
                } else if (item.id === 'games') {
                  navigate('/admin/games')
                } else if (item.id === 'items') {
                  navigate('/admin/items')
                }
              }}
            >
              <span style={styles.navIcon}>{item.icon}</span>
              {item.label}
            </button>
          ))}
          <div style={styles.navLabel}>System</div>
          {[
            { id: 'settings', label: 'Settings', icon: '⚙️' },
            { id: 'logs', label: 'Audit Logs', icon: '📋' },
          ].map((item) => (
            <button
              key={item.id}
              style={styles.navItem(activePage === item.id)}
              type="button"
              onClick={() => {
                if (item.id === 'settings') {
                  navigate('/admin/settings')
                }
              }}
            >
              <span style={styles.navIcon}>{item.icon}</span>
              {item.label}
            </button>
          ))}
        </nav>

        <div
          style={{
            padding: '16px 20px',
            borderTop: `1px solid ${styles.COLORS.border}`,
            display: 'flex',
            alignItems: 'center',
            gap: '10px',
          }}
        >
          <div style={{ ...styles.avatar, width: '32px', height: '32px', fontSize: '13px' }}>A</div>
          <div>
            <div style={{ fontSize: '13px', fontWeight: '500' }}>Admin</div>
            <div style={{ fontSize: '11px', color: styles.COLORS.textMuted }}>Super Admin</div>
          </div>
        </div>
      </aside>

      <main style={styles.main}>
        <header style={styles.topbar}>
          <span style={styles.pageTitle}>{title}</span>
          <div style={styles.topbarRight}>
            <span style={{ fontSize: '12px', color: styles.COLORS.textMuted }}>
              {new Date().toLocaleDateString('ro-RO', { day: 'numeric', month: 'long', year: 'numeric' })}
            </span>
            <div
              style={{
                width: '8px',
                height: '8px',
                borderRadius: '50%',
                backgroundColor: styles.COLORS.green,
                boxShadow: `0 0 6px ${styles.COLORS.green}`,
              }}
            />
            <span style={{ fontSize: '12px', color: styles.COLORS.textSecondary }}>Live</span>
            <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
              <div style={styles.avatar}>A</div>
              <button type="button" style={{ ...styles.btn('secondary'), padding: '8px 14px' }} onClick={onLogout}>
                Logout
              </button>
            </div>
          </div>
        </header>

        <div style={styles.content}>{children}</div>
      </main>
    </div>
  )
}

function AdminProfileRoute({ players, hideEditButton = false }) {
  const { playerId } = useParams()
  const player = players.find((p) => p.id === playerId) ?? null
  return <ProfilePage player={player} hideEditButton={hideEditButton} />
}

export default function App() {
  const [players, setPlayers] = useState(initialPlayers)
  const [session, setSession] = useState({ authenticated: false, mode: null })
  const [lastViewedPlayerId, setLastViewedPlayerId] = useState(null)
  const [loading, setLoading] = useState(true)
  const navigate = useNavigate()
  const location = useLocation()
  const isAdminRoute = location.pathname.startsWith('/admin')

  const userProfile = initialUser

  useEffect(() => {
    const token = localStorage.getItem('authToken')
    const userStr = localStorage.getItem('currentUser')
    
    if (token && userStr) {
      try {
        const user = JSON.parse(userStr)
        const mode = user.role || (user.isAdmin ? 'admin' : 'user')
        setSession({ authenticated: true, mode })
      } catch (err) {
        console.error('Failed to restore session:', err)
        localStorage.removeItem('authToken')
        localStorage.removeItem('currentUser')
      }
    }
    setLoading(false)
  }, [])

  const handleUserLogin = () => {
    setSession({ authenticated: true, mode: 'user' })
    navigate('/profile')
  }

  const handleAdminLogin = () => {
    setSession({ authenticated: true, mode: 'admin' })
    navigate('/admin')
  }

  const handleDevLogin = () => {
    setSession({ authenticated: true, mode: 'dev' })
    navigate('/dev/games')
  }

  const handleLogout = () => {
    authAPI.logout()
    setSession({ authenticated: false, mode: null })
    const path = location.pathname
    if (path.startsWith('/admin')) {
      navigate('/admin')
    } else if (path.startsWith('/dev')) {
      navigate('/dev')
    } else {
      navigate('/')
    }
  }

  const handleViewPlayer = (playerId) => {
    setLastViewedPlayerId(playerId)
    navigate(`/admin/profile/${playerId}`)
  }

  const handleDeletePlayer = (playerId) => {
    setPlayers((prev) => prev.filter((player) => player.id !== playerId))
    if (location.pathname === `/admin/profile/${playerId}`) {
      navigate('/admin')
    }
  }

  if (loading) {
    return (
      <div style={{
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        minHeight: '100vh',
        backgroundColor: styles.COLORS.bg,
        color: styles.COLORS.textPrimary
      }}>
        <div>Loading...</div>
      </div>
    )
  }

  return (
    <Routes>
      <Route
        path="/"
        element={
          session.authenticated && session.mode === 'user' ? (
            <Navigate to="/profile" replace />
          ) : (
            <LoginPage mode="user" onLogin={handleUserLogin} />
          )
        }
      />
      <Route
        path="/profile"
        element={
          session.authenticated && session.mode === 'user' ? (
            <div style={{ backgroundColor: styles.COLORS.bg, minHeight: '100vh', color: styles.COLORS.textPrimary }}>
              <header style={{ height: '60px', borderBottom: `1px solid ${styles.COLORS.border}`, display: 'flex', alignItems: 'center', justifyContent: 'space-between', padding: '0 28px', backgroundColor: styles.COLORS.bgCard, position: 'sticky', top: 0, zIndex: 5 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                  <span style={{ fontSize: '18px' }}>🎮</span>
                  <span style={{ fontSize: '15px', fontWeight: '600', color: styles.COLORS.amber }}>Player Portal</span>
                </div>
                <button type="button" style={{ ...styles.btn('secondary'), padding: '8px 14px' }} onClick={handleLogout}>Logout</button>
              </header>
              <div style={{ padding: '28px' }}>
                <div style={{ marginBottom: '24px' }}>
                  <div style={{ fontSize: '28px', fontWeight: '700', marginBottom: '10px' }}>Salut, {userProfile.name}</div>
                  <div style={{ color: styles.COLORS.textSecondary, fontSize: '14px' }}>Profilul tău și leaderboard.</div>
                </div>
                <ProfilePage player={userProfile} showLeaderboard leaderboard={players} hideEditButton={false} />
              </div>
            </div>
          ) : (
            <Navigate to="/" replace />
          )
        }
      />
      <Route
        path="/admin"
        element={
          session.authenticated && session.mode === 'admin' ? (
            <AdminLayout title="Players List" currentPlayerId={lastViewedPlayerId} onLogout={handleLogout}>
              <PlayersPage players={players} onViewPlayer={handleViewPlayer} onDeletePlayer={handleDeletePlayer} />
            </AdminLayout>
          ) : (
            <LoginPage mode="admin" onLogin={handleAdminLogin} />
          )
        }
      />
      <Route
        path="/admin/profile"
        element={
          session.authenticated && session.mode === 'admin' ? (
            <AdminLayout title="Player Profile" currentPlayerId={lastViewedPlayerId} onLogout={handleLogout}>
              <ProfilePage player={null} />
            </AdminLayout>
          ) : (
            <Navigate to="/admin" replace />
          )
        }
      />
      <Route
        path="/admin/profile/:playerId"
        element={
          session.authenticated && session.mode === 'admin' ? (
            <AdminLayout title="Player Profile" currentPlayerId={lastViewedPlayerId} onLogout={handleLogout}>
              <AdminProfileRoute players={players} hideEditButton={true} />
            </AdminLayout>
          ) : (
            <Navigate to="/admin" replace />
          )
        }
      />
      <Route
        path="/admin/games"
        element={
          session.authenticated && session.mode === 'admin' ? (
            <AdminLayout title="Games & Versions" currentPlayerId={lastViewedPlayerId} onLogout={handleLogout}>
              <GamesPage />
            </AdminLayout>
          ) : (
            <Navigate to="/admin" replace />
          )
        }
      />
      <Route
        path="/admin/items"
        element={
          session.authenticated && session.mode === 'admin' ? (
            <AdminLayout title="Items, Gifts & Leaderboard" currentPlayerId={lastViewedPlayerId} onLogout={handleLogout}>
              <ItemsPage />
            </AdminLayout>
          ) : (
            <Navigate to="/admin" replace />
          )
        }
      />
      <Route
        path="/admin/settings"
        element={
          session.authenticated && session.mode === 'admin' ? (
            <AdminLayout title="Settings" currentPlayerId={lastViewedPlayerId} onLogout={handleLogout}>
              <SettingsPage />
            </AdminLayout>
          ) : (
            <Navigate to="/admin" replace />
          )
        }
      />
      <Route
        path="/dev"
        element={
          session.authenticated && session.mode === 'dev' ? (
            <Navigate to="/dev/games" replace />
          ) : (
            <LoginPage mode="dev" onLogin={handleDevLogin} />
          )
        }
      />
      <Route
        path="/dev/games"
        element={
          session.authenticated && session.mode === 'dev' ? (
            <div style={{ backgroundColor: styles.COLORS.bg, minHeight: '100vh', color: styles.COLORS.textPrimary }}>
              <header style={{ height: '60px', borderBottom: `1px solid ${styles.COLORS.border}`, display: 'flex', alignItems: 'center', justifyContent: 'space-between', padding: '0 28px', backgroundColor: styles.COLORS.bgCard, position: 'sticky', top: 0, zIndex: 5 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                  <span style={{ fontSize: '18px' }}>⚡</span>
                  <span style={{ fontSize: '15px', fontWeight: '600', color: '#22d3ee' }}>Developer Portal</span>
                </div>
                <button type="button" style={{ ...styles.btn('secondary'), padding: '8px 14px' }} onClick={handleLogout}>Logout</button>
              </header>
              <div style={{ padding: '28px' }}>
                <DevGamesPage />
              </div>
            </div>
          ) : (
            <Navigate to="/dev" replace />
          )
        }
      />
      <Route
        path="*"
        element={
          session.authenticated ? (
            session.mode === 'admin' ? <Navigate to="/admin" replace />
            : session.mode === 'dev' ? <Navigate to="/dev/games" replace />
            : <Navigate to="/profile" replace />
          ) : isAdminRoute ? (
            <Navigate to="/admin" replace />
          ) : location.pathname.startsWith('/dev') ? (
            <Navigate to="/dev" replace />
          ) : (
            <Navigate to="/" replace />
          )
        }
      />
    </Routes>
  )
}
