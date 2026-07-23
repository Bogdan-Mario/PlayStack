import { useState } from 'react'
import { styles, COLORS } from '../styles'

function ToggleSetting({ label, description, value, onChange }) {
  return (
    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '16px 0', borderBottom: `1px solid ${COLORS.border}` }}>
      <div>
        <div style={{ fontSize: '14px', fontWeight: '600', marginBottom: '4px' }}>{label}</div>
        <div style={{ fontSize: '12px', color: COLORS.textSecondary }}>{description}</div>
      </div>
      <button
        type="button"
        style={{
          width: '48px',
          height: '28px',
          borderRadius: '14px',
          border: 'none',
          backgroundColor: value ? COLORS.green : COLORS.border,
          cursor: 'pointer',
          transition: 'background-color 0.3s',
          display: 'flex',
          alignItems: 'center',
          paddingLeft: value ? '24px' : '4px',
          paddingRight: value ? '4px' : '24px',
        }}
        onClick={() => onChange(!value)}
      >
        <div style={{ width: '20px', height: '20px', borderRadius: '10px', backgroundColor: '#fff' }} />
      </button>
    </div>
  )
}

export default function SettingsPage() {
  const [settings, setSettings] = useState({
    maintenanceMode: false,
    allowNewRegistrations: true,
    emailNotifications: true,
    debugMode: false,
  })

  const handleSettingChange = (key, value) => {
    setSettings((prev) => ({ ...prev, [key]: value }))
  }

  return (
    <div>
      <div style={styles.twoCol}>
        <div style={styles.card}>
          <div style={styles.cardHeader}>
            <span style={styles.cardTitle}>Server Settings</span>
          </div>
          <div style={{ padding: '20px' }}>
            <ToggleSetting
              label="Maintenance Mode"
              description="Prevent players from logging in during maintenance"
              value={settings.maintenanceMode}
              onChange={(val) => handleSettingChange('maintenanceMode', val)}
            />
            <ToggleSetting
              label="Allow New Registrations"
              description="Enable/disable new player account creation"
              value={settings.allowNewRegistrations}
              onChange={(val) => handleSettingChange('allowNewRegistrations', val)}
            />
            <ToggleSetting
              label="Email Notifications"
              description="Send email notifications to players"
              value={settings.emailNotifications}
              onChange={(val) => handleSettingChange('emailNotifications', val)}
            />
            <ToggleSetting
              label="Debug Mode"
              description="Enable debug logging and detailed error messages"
              value={settings.debugMode}
              onChange={(val) => handleSettingChange('debugMode', val)}
            />
          </div>
        </div>

        <div style={styles.card}>
          <div style={styles.cardHeader}>
            <span style={styles.cardTitle}>Quick Actions</span>
          </div>
          <div style={{ padding: '20px', display: 'flex', flexDirection: 'column', gap: '10px' }}>
            <button style={{ ...styles.btn('ghost'), width: '100%', padding: '12px' }}>🔄 Clear Cache</button>
            <button style={{ ...styles.btn('ghost'), width: '100%', padding: '12px' }}>📊 Generate Report</button>
            <button style={{ ...styles.btn('ghost'), width: '100%', padding: '12px' }}>🔐 Backup Database</button>
            <button style={{ ...styles.btn('ghost'), color: COLORS.red, width: '100%', padding: '12px' }}>⚠️ Restart Services</button>
          </div>
        </div>
      </div>

      <div style={styles.card}>
        <div style={styles.cardHeader}>
          <span style={styles.cardTitle}>API Keys & Webhooks</span>
        </div>
        <table style={styles.table}>
          <thead>
            <tr>
              {['Name', 'Key', 'Created', 'Status', 'Actions'].map((h) => (
                <th key={h} style={styles.th}>{h}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {[
              { name: 'Discord Integration', key: 'sk_live_abc123...', created: '2025-01-15', status: 'active' },
              { name: 'Analytics API', key: 'sk_test_def456...', created: '2025-02-01', status: 'active' },
            ].map((key) => (
              <tr key={key.name}>
                <td style={styles.td}>
                  <div style={{ fontWeight: '600' }}>{key.name}</div>
                </td>
                <td style={{ ...styles.td, fontFamily: 'monospace', fontSize: '12px' }}>{key.key}</td>
                <td style={styles.td}>{key.created}</td>
                <td style={styles.td}>
                  <span style={{ padding: '3px 8px', borderRadius: '999px', backgroundColor: COLORS.greenSoft, color: COLORS.green, fontSize: '11px', fontWeight: '600' }}>
                    {key.status}
                  </span>
                </td>
                <td style={styles.td}>
                  <button style={{ ...styles.btn('ghost'), padding: '4px 10px', fontSize: '12px' }}>Rotate</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}
