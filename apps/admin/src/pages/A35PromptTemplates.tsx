import { useEffect, useMemo, useState } from 'react'
import { appEnv } from '../env'

export type SceneCode = 'S01' | 'S02' | 'S03' | 'S04' | 'S05' | 'S06'
export type LearningMode = 'memory' | 'notes' | 'step_by_step'

export interface PromptTemplate {
  id: string
  kind: 'scene' | 'learning_mode'
  key: SceneCode | LearningMode
  title: string
  body: string
  updatedAt: string
}

const SCENE_KEYS: SceneCode[] = ['S01', 'S02', 'S03', 'S04', 'S05', 'S06']
const LEARNING_KEYS: { key: LearningMode; title: string }[] = [
  { key: 'memory', title: '记忆模式' },
  { key: 'notes', title: '笔记' },
  { key: 'step_by_step', title: '逐步讲解' },
]

const STORAGE_KEY = 'qlutch.a35.prompt-templates.v1'

function defaults(): PromptTemplate[] {
  const now = new Date().toISOString()
  const scenes = SCENE_KEYS.map((key) => ({
    id: 'scene-' + key,
    kind: 'scene' as const,
    key,
    title: key + ' 场景模板',
    body:
      key === 'S01'
        ? '模板 S01。只根据这一次给出的单个片段输出 JSON，不要输出其它文字。对象形状：{"catalogs":[{"title":"","chapters":[{"title":"","points":[{"title":""}]}]}]}。标题保持简短。'
        : key === 'S02'
          ? '模板 S02。只根据节点标题输出 JSON {"questions":[{"stem":""}]}。题干数量有限。不要输出材料正文。'
          : '模板 ' + key + '。按场景需要填写提示词。',
    updatedAt: now,
  }))
  const learning = LEARNING_KEYS.map(({ key, title }) => ({
    id: 'learn-' + key,
    kind: 'learning_mode' as const,
    key,
    title,
    body: title + '专用提示词：在地图与题卡生成时强调该学习方式的目标，保持输出结构化。',
    updatedAt: now,
  }))
  return [...scenes, ...learning]
}

function loadLocal(): PromptTemplate[] {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (!raw) return defaults()
    const parsed = JSON.parse(raw) as PromptTemplate[]
    if (!Array.isArray(parsed) || parsed.length === 0) return defaults()
    return parsed
  } catch {
    return defaults()
  }
}

function saveLocal(rows: PromptTemplate[]) {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(rows))
}

async function tryFetchRemote(): Promise<PromptTemplate[] | null> {
  const env = appEnv()
  const base = (env as { apiBase?: string }).apiBase
  if (!base) return null
  try {
    const res = await fetch(base.replace(/\/$/, '') + '/v1/admin/prompt-templates', {
      headers: { Accept: 'application/json' },
    })
    if (!res.ok) return null
    const body = (await res.json()) as { items?: PromptTemplate[] }
    if (!body.items?.length) return null
    return body.items
  } catch {
    return null
  }
}

async function trySaveRemote(row: PromptTemplate): Promise<boolean> {
  const env = appEnv()
  const base = (env as { apiBase?: string }).apiBase
  if (!base) return false
  try {
    const res = await fetch(base.replace(/\/$/, '') + '/v1/admin/prompt-templates/' + encodeURIComponent(row.id), {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
      body: JSON.stringify(row),
    })
    return res.ok
  } catch {
    return false
  }
}

export function A35PromptTemplates() {
  const [rows, setRows] = useState<PromptTemplate[]>(() => loadLocal())
  const [selectedId, setSelectedId] = useState<string>(() => loadLocal()[0]?.id ?? '')
  const [draft, setDraft] = useState('')
  const [notice, setNotice] = useState('')
  const selected = useMemo(() => rows.find((r) => r.id === selectedId) ?? rows[0], [rows, selectedId])

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      const remote = await tryFetchRemote()
      if (cancelled || !remote) return
      setRows(remote)
      saveLocal(remote)
      setSelectedId(remote[0]?.id ?? '')
    })()
    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    setDraft(selected?.body ?? '')
  }, [selected?.id])

  const scenes = rows.filter((r) => r.kind === 'scene')
  const learning = rows.filter((r) => r.kind === 'learning_mode')

  async function onSave() {
    if (!selected) return
    const nextRow: PromptTemplate = {
      ...selected,
      body: draft,
      updatedAt: new Date().toISOString(),
    }
    const next = rows.map((r) => (r.id === nextRow.id ? nextRow : r))
    setRows(next)
    saveLocal(next)
    const remoteOk = await trySaveRemote(nextRow)
    setNotice(remoteOk ? '已保存到服务端与本地' : '已保存到本地（服务端暂不可达时仍可编辑）')
  }

  return (
    <div style={{ display: 'grid', gridTemplateColumns: '280px 1fr', gap: 16, padding: 16 }}>
      <aside>
        <h2 style={{ marginTop: 0 }}>A35 提示词模板</h2>
        <p style={{ color: '#64748b', fontSize: 13 }}>
          现状：仓内原无独立 S01–S06 页面。本页同时保留场景维度与学习方式维度。
        </p>
        <h3>场景 S01–S06</h3>
        <ul style={{ listStyle: 'none', padding: 0 }}>
          {scenes.map((row) => (
            <li key={row.id}>
              <button
                type="button"
                onClick={() => setSelectedId(row.id)}
                style={{
                  width: '100%',
                  textAlign: 'left',
                  padding: '8px 10px',
                  marginBottom: 6,
                  borderRadius: 8,
                  border: row.id === selected?.id ? '1px solid #0f172a' : '1px solid #e2e8f0',
                  background: row.id === selected?.id ? '#f8fafc' : '#fff',
                }}
              >
                {row.title}
              </button>
            </li>
          ))}
        </ul>
        <h3>学习方式</h3>
        <ul style={{ listStyle: 'none', padding: 0 }}>
          {learning.map((row) => (
            <li key={row.id}>
              <button
                type="button"
                onClick={() => setSelectedId(row.id)}
                style={{
                  width: '100%',
                  textAlign: 'left',
                  padding: '8px 10px',
                  marginBottom: 6,
                  borderRadius: 8,
                  border: row.id === selected?.id ? '1px solid #0f172a' : '1px solid #e2e8f0',
                  background: row.id === selected?.id ? '#f8fafc' : '#fff',
                }}
              >
                {row.title}
              </button>
            </li>
          ))}
        </ul>
      </aside>
      <section>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <h2 style={{ marginTop: 0 }}>{selected?.title ?? '提示词'}</h2>
          <button type="button" onClick={onSave}>
            保存
          </button>
        </div>
        <textarea
          value={draft}
          onChange={(e) => setDraft(e.target.value)}
          rows={22}
          style={{ width: '100%', fontFamily: 'ui-monospace, SFMono-Regular, Menlo, monospace', fontSize: 13 }}
        />
        {notice ? <p style={{ color: '#166534' }}>{notice}</p> : null}
      </section>
    </div>
  )
}
