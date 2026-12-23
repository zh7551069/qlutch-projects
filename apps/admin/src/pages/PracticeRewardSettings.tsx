import { useEffect, useState } from 'react'
import { apiBase } from '../env'

type RewardConfig = {
  egg_questions_after_first: number
}

async function fetchConfig(): Promise<RewardConfig | null> {
  try {
    const res = await fetch(apiBase() + '/v1/admin/practice-reward-config')
    if (!res.ok) return null
    return (await res.json()) as RewardConfig
  } catch {
    return null
  }
}

async function saveConfig(egg: number): Promise<RewardConfig | null> {
  try {
    const res = await fetch(apiBase() + '/v1/admin/practice-reward-config', {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ egg_questions_after_first: egg }),
    })
    if (!res.ok) return null
    return (await res.json()) as RewardConfig
  } catch {
    return null
  }
}

export function PracticeRewardSettings() {
  const [egg, setEgg] = useState(5)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  useEffect(() => {
    void (async () => {
      setLoading(true)
      const remote = await fetchConfig()
      if (!remote) {
        setError('无法读取刷题奖励配置，请确认 API 地址与后管环境一致。')
        setLoading(false)
        return
      }
      setEgg(remote.egg_questions_after_first)
      setError('')
      setLoading(false)
    })()
  }, [])

  async function onSave() {
    const n = Number(egg)
    if (!Number.isFinite(n) || n < 1) {
      setError('今日蛋之后每天题数须为大于等于 1 的整数。')
      return
    }
    const saved = await saveConfig(Math.floor(n))
    if (!saved) {
      setNotice('')
      setError('保存失败：服务端不可达或校验未通过。')
      return
    }
    setEgg(saved.egg_questions_after_first)
    setError('')
    setNotice('已保存。之后每天答满该题数会出现今日蛋（账号首颗仍为第 1 题）。')
  }

  return (
    <div style={{ maxWidth: 560 }}>
      <h1 style={{ fontSize: 22, margin: '0 0 8px' }}>刷题奖励配置</h1>
      <p style={{ color: '#64748b', marginTop: 0 }}>
        配置今日蛋在账号首颗之后、每天需要累计答过的题数。可动态修改，不依赖环境变量。
      </p>
      {loading ? <p>加载中…</p> : null}
      {error ? <p style={{ color: '#b91c1c' }}>{error}</p> : null}
      {notice ? <p style={{ color: '#047857' }}>{notice}</p> : null}
      <label style={{ display: 'block', fontWeight: 600, marginBottom: 8 }}>
        今日蛋之后每天题数
        <input
          type="number"
          min={1}
          value={egg}
          onChange={(e) => setEgg(Number(e.target.value))}
          style={{ display: 'block', marginTop: 8, padding: '8px 12px', width: 160 }}
        />
      </label>
      <button type="button" onClick={() => void onSave()} style={{ marginTop: 16, padding: '8px 16px' }}>
        保存
      </button>
    </div>
  )
}
