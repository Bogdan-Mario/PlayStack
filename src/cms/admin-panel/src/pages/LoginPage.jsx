import { useState } from 'react'
import { styles, COLORS } from '../styles'
import * as authAPI from '../api/auth'

const MODE_CONFIG = {
  admin: {
    icon: '🛡️',
    accent: '#7c3aed',
    loginTitle: 'Admin Login',
    registerTitle: 'Creare cont Admin',
    loginSubtitle: 'Autentificare în consola de administrare.',
    registerSubtitle: 'Cont nou cu acces la panoul de administrare.',
    loginBtn: 'Autentificare',
    registerBtn: 'Creare cont',
    usernamePlaceholder: 'admin_username',
    registerNote: 'Contul va fi creat cu rol PLAYER. Un super-admin trebuie să îi atribuie rolul ADMIN ulterior.',
  },
  dev: {
    icon: '⚡',
    accent: '#22d3ee',
    loginTitle: 'Developer Login',
    registerTitle: 'Creare cont Developer',
    loginSubtitle: 'Autentificare în portalul de dezvoltare.',
    registerSubtitle: 'Cont nou pentru echipa de dezvoltare.',
    loginBtn: 'Conectare',
    registerBtn: 'Creare cont',
    usernamePlaceholder: 'dev_username',
    registerNote: 'Contul va fi creat cu rol PLAYER. Un admin trebuie să îi atribuie rolul DEVELOPER ulterior.',
  },
  user: {
    icon: '🎮',
    accent: '#f59e0b',
    loginTitle: 'Player Login',
    registerTitle: 'Înregistrare Player',
    loginSubtitle: 'Autentificare pe profilul tău și leaderboard.',
    registerSubtitle: 'Creează-ți un cont de jucător gratuit.',
    loginBtn: 'Intră în cont',
    registerBtn: 'Creează cont',
    usernamePlaceholder: 'username',
    registerNote: null,
  },
}

export default function LoginPage({ onLogin, mode = 'user' }) {
  const [isRegister, setIsRegister] = useState(false)
  const [username, setUsername] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  const cfg = MODE_CONFIG[mode] || MODE_CONFIG.user

  const resetForm = () => {
    setUsername('')
    setEmail('')
    setPassword('')
    setConfirmPassword('')
    setError('')
    setSuccess('')
  }

  const handleToggle = (toRegister) => {
    resetForm()
    setIsRegister(toRegister)
  }

  const handleLogin = async (e) => {
    e.preventDefault()
    setError('')
    setLoading(true)
    try {
      const response = await authAPI.login(username, password)
      const { accessToken, player } = response.data
      localStorage.setItem('authToken', accessToken)
      localStorage.setItem('currentUser', JSON.stringify({
        playerId: player.id,
        username: player.username,
        isAdmin: mode === 'admin',
        role: mode,
      }))
      onLogin()
    } catch (err) {
      setError(err.response?.data?.message || err.message || 'Autentificare eșuată')
    } finally {
      setLoading(false)
    }
  }

  const handleRegister = async (e) => {
    e.preventDefault()
    setError('')
    if (password !== confirmPassword) {
      setError('Parolele nu coincid.')
      return
    }
    if (password.length < 8) {
      setError('Parola trebuie să aibă minim 8 caractere.')
      return
    }
    if (username.length < 3) {
      setError('Username-ul trebuie să aibă minim 3 caractere.')
      return
    }
    setLoading(true)
    try {
      const response = await authAPI.register(username, password, email)
      const { accessToken, player } = response.data
      localStorage.setItem('authToken', accessToken)
      localStorage.setItem('currentUser', JSON.stringify({
        playerId: player.id,
        username: player.username,
        isAdmin: mode === 'admin',
        role: mode,
      }))
      onLogin()
    } catch (err) {
      setError(err.response?.data?.message || err.message || 'Înregistrare eșuată')
    } finally {
      setLoading(false)
    }
  }

  const title = isRegister ? cfg.registerTitle : cfg.loginTitle
  const subtitle = isRegister ? cfg.registerSubtitle : cfg.loginSubtitle

  return (
    <div style={{
      minHeight: '100vh',
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'center',
      background: 'linear-gradient(180deg, #070a12 0%, #02030a 100%)',
      padding: '24px',
    }}>
      <div style={{ ...styles.loginCard, maxWidth: '440px' }}>

        {/* Header */}
        <div style={styles.loginHeader}>
          <div style={{
            width: '44px',
            height: '44px',
            borderRadius: '14px',
            background: `linear-gradient(135deg, ${cfg.accent}, #a78bfa)`,
            display: 'grid',
            placeItems: 'center',
            fontSize: '20px',
            flexShrink: 0,
          }}>
            {cfg.icon}
          </div>
          <div>
            <h1 style={{ margin: 0, fontSize: '22px', color: '#fff' }}>{title}</h1>
            <p style={{ margin: '4px 0 0', color: COLORS.textSecondary, fontSize: '13px' }}>{subtitle}</p>
          </div>
        </div>

        {/* Toggle login / register */}
        <div style={{
          display: 'flex',
          backgroundColor: COLORS.bg,
          borderRadius: '10px',
          padding: '4px',
          marginBottom: '24px',
          gap: '4px',
        }}>
          {['login', 'register'].map((tab) => {
            const active = (tab === 'register') === isRegister
            return (
              <button
                key={tab}
                type="button"
                onClick={() => handleToggle(tab === 'register')}
                style={{
                  flex: 1,
                  padding: '8px',
                  borderRadius: '8px',
                  border: 'none',
                  fontSize: '13px',
                  fontWeight: '600',
                  cursor: 'pointer',
                  backgroundColor: active ? cfg.accent : 'transparent',
                  color: active ? '#fff' : COLORS.textSecondary,
                  transition: 'all 0.2s',
                }}
              >
                {tab === 'login' ? 'Autentificare' : 'Înregistrare'}
              </button>
            )
          })}
        </div>

        {/* Error / Success */}
        {error && (
          <div style={{
            marginBottom: '16px',
            padding: '11px 14px',
            background: '#7f1d1d',
            border: '1px solid #991b1b',
            borderRadius: '8px',
            color: '#fca5a5',
            fontSize: '13px',
          }}>
            ⚠️ {error}
          </div>
        )}
        {success && (
          <div style={{
            marginBottom: '16px',
            padding: '11px 14px',
            background: '#14532d',
            border: '1px solid #166534',
            borderRadius: '8px',
            color: '#86efac',
            fontSize: '13px',
          }}>
            ✅ {success}
          </div>
        )}

        {/* LOGIN FORM */}
        {!isRegister && (
          <form onSubmit={handleLogin} style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
            <div>
              <label style={styles.loginLabel} htmlFor="username">Username</label>
              <input
                id="username"
                type="text"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                style={styles.loginInput}
                placeholder={cfg.usernamePlaceholder}
                disabled={loading}
                required
              />
            </div>
            <div>
              <label style={styles.loginLabel} htmlFor="password">Parolă</label>
              <input
                id="password"
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                style={styles.loginInput}
                placeholder="••••••••"
                disabled={loading}
                required
              />
            </div>
            <button
              type="submit"
              style={{ ...styles.loginButton, opacity: loading ? 0.6 : 1, cursor: loading ? 'not-allowed' : 'pointer' }}
              disabled={loading}
            >
              {loading ? 'Se încarcă...' : cfg.loginBtn}
            </button>
          </form>
        )}

        {/* REGISTER FORM */}
        {isRegister && (
          <form onSubmit={handleRegister} style={{ display: 'flex', flexDirection: 'column', gap: '14px' }}>
            <div>
              <label style={styles.loginLabel} htmlFor="reg-username">Username</label>
              <input
                id="reg-username"
                type="text"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                style={styles.loginInput}
                placeholder={cfg.usernamePlaceholder}
                disabled={loading}
                minLength={3}
                maxLength={32}
                required
              />
            </div>
            <div>
              <label style={styles.loginLabel} htmlFor="reg-email">Email</label>
              <input
                id="reg-email"
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                style={styles.loginInput}
                placeholder="exemplu@email.com"
                disabled={loading}
                required
              />
            </div>
            <div>
              <label style={styles.loginLabel} htmlFor="reg-password">Parolă</label>
              <input
                id="reg-password"
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                style={styles.loginInput}
                placeholder="Minim 8 caractere"
                disabled={loading}
                minLength={8}
                required
              />
            </div>
            <div>
              <label style={styles.loginLabel} htmlFor="reg-confirm">Confirmă parola</label>
              <input
                id="reg-confirm"
                type="password"
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                style={{
                  ...styles.loginInput,
                  borderColor: confirmPassword && confirmPassword !== password ? COLORS.red : COLORS.border,
                }}
                placeholder="Repetă parola"
                disabled={loading}
                required
              />
            </div>

            {cfg.registerNote && (
              <div style={{
                padding: '10px 12px',
                backgroundColor: `${cfg.accent}18`,
                border: `1px solid ${cfg.accent}44`,
                borderRadius: '8px',
                fontSize: '12px',
                color: COLORS.textSecondary,
                lineHeight: '1.5',
              }}>
                ℹ️ {cfg.registerNote}
              </div>
            )}

            <button
              type="submit"
              style={{ ...styles.loginButton, opacity: loading ? 0.6 : 1, cursor: loading ? 'not-allowed' : 'pointer' }}
              disabled={loading}
            >
              {loading ? 'Se procesează...' : cfg.registerBtn}
            </button>
          </form>
        )}
      </div>
    </div>
  )
}
