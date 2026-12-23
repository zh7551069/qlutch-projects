import { useEffect, useMemo, useState, type CSSProperties } from 'react'
import { apiBase } from '../env'

export type SceneCode = 'S01' | 'S02' | 'S03' | 'S04' | 'S05' | 'S06'
export type LearningMode = 'memory' | 'notes' | 'step_by_step'

export interface PromptTemplate {
  id: string
  kind: 'scene' | 'learning_mode'
  key: SceneCode | LearningMode
  title: string
  body: string
  bodySource?: 'legacy' | 'managed'
  usageStatus?: 'active' | 'unused' | 'not_open'
  currentVersionNo?: number
  updatedAt: string
}

export interface PromptVersion {
  versionId: string
  templateId: string
  versionNo: number
  title: string
  body: string
  source: 'save' | 'rollback' | 'seed'
  rolledBackFromVersionNo?: number | null
  createdAt: string
}

const NATURAL_TITLE: Record<string, string> = {
  S01: '导入资料生成知识地图',
  S02: 'AI 生成题卡',
  S03: '未使用（S03）',
  S04: '未使用（S04）',
  S05: '未使用（S05）',
  S06: '未使用（S06）',
  memory: '记忆模式补充要求',
  notes: '笔记（暂未开放）',
  step_by_step: '逐步讲解（暂未开放）',
}

function displayTitle(row: PromptTemplate): string {
  return NATURAL_TITLE[row.key] || row.title || row.key
}

function usageLabel(row: PromptTemplate): string {
  if (row.usageStatus === 'unused') return '未使用'
  if (row.usageStatus === 'not_open') return '暂未开放'
  if (row.key === 'S03' || row.key === 'S04' || row.key === 'S05' || row.key === 'S06') return '未使用'
  if (row.key === 'notes' || row.key === 'step_by_step') return '暂未开放'
  return ''
}

async function fetchRemote(): Promise<PromptTemplate[] | null> {
  const base = apiBase().replace(/\/$/, '')
  try {
    const res = await fetch(base + '/v1/admin/prompt-templates', {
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

async function saveRemote(row: PromptTemplate): Promise<PromptTemplate | null> {
  const base = apiBase().replace(/\/$/, '')
  try {
    const res = await fetch(base + '/v1/admin/prompt-templates/' + encodeURIComponent(row.id), {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
      body: JSON.stringify({ title: row.title, body: row.body, kind: row.kind, key: row.key }),
    })
    if (!res.ok) return null
    return (await res.json()) as PromptTemplate
  } catch {
    return null
  }
}

async function fetchVersions(id: string): Promise<PromptVersion[]> {
  const base = apiBase().replace(/\/$/, '')
  try {
    const res = await fetch(base + '/v1/admin/prompt-templates/' + encodeURIComponent(id) + '/versions', {
      headers: { Accept: 'application/json' },
    })
    if (!res.ok) return []
    const body = (await res.json()) as { items?: PromptVersion[] }
    return body.items ?? []
  } catch {
    return []
  }
}

async function rollbackRemote(id: string, versionNo: number): Promise<PromptTemplate | null> {
  const base = apiBase().replace(/\/$/, '')
  try {
    const res = await fetch(base + '/v1/admin/prompt-templates/' + encodeURIComponent(id) + '/rollback', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
      body: JSON.stringify({ versionNo }),
    })
    if (!res.ok) return null
    return (await res.json()) as PromptTemplate
  } catch {
    return null
  }
}

const listBtnStyle = (active: boolean): CSSProperties => ({
  width: '100%',
  textAlign: 'left',
  padding: '8px 10px',
  marginBottom: 6,
  borderRadius: 8,
  border: active ? '1px solid #0f172a' : '1px solid #e2e8f0',
  background: active ? '#f8fafc' : '#fff',
  color: '#0f172a',
})

export function A35PromptTemplates() {
  const [rows, setRows] = useState<PromptTemplate[]>([])
  const [selectedId, setSelectedId] = useState('')
  const [draftBody, setDraftBody] = useState('')
  const [draftTitle, setDraftTitle] = useState('')
  const [notice, setNotice] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [versions, setVersions] = useState<PromptVersion[]>([])
  const [preview, setPreview] = useState<PromptVersion | null>(null)

  const selected = useMemo(() => rows.find((r) => r.id === selectedId) ?? rows[0], [rows, selectedId])

  async function reload() {
    setLoading(true)
    setError('')
    const remote = await fetchRemote()
    if (!remote) {
      setError('无法从服务端读取提示词。请确认 API 地址与后管环境一致。')
      setRows([])
      setLoading(false)
      return
    }
    setRows(remote)
    const keep = remote.find((r) => r.id === selectedId) ?? remote[0]
    setSelectedId(keep?.id ?? '')
    setLoading(false)
  }

  useEffect(() => {
    void reload()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  useEffect(() => {
    if (!selected) {
      setDraftBody('')
      setDraftTitle('')
      setVersions([])
      setPreview(null)
      return
    }
    setDraftBody(selected.body)
    setDraftTitle(displayTitle(selected))
    setPreview(null)
    void fetchVersions(selected.id).then(setVersions)
  }, [selected?.id, selected?.updatedAt])

  const activeScenes = rows.filter((r) => r.kind === 'scene' && (r.key === 'S01' || r.key === 'S02'))
  const unusedScenes = rows.filter((r) => r.kind === 'scene' && !(r.key === 'S01' || r.key === 'S02'))
  const learning = rows.filter((r) => r.kind === 'learning_mode')

  async function onSave() {
    if (!selected) return
    const payload: PromptTemplate = {
      ...selected,
      title: draftTitle.trim() || displayTitle(selected),
      body: draftBody,
    }
    const saved = await saveRemote(payload)
    if (!saved) {
      setNotice('')
      setError('保存失败：服务端不可达或校验未通过。未写入本地兜底，请检查 API。')
      return
    }
    setError('')
    setNotice(`已保存为第 ${saved.currentVersionNo ?? '?'} 版，生成将使用这份正文。`)
    await reload()
  }

  async function onRollback(versionNo: number) {
    if (!selected) return
    if (!window.confirm(`确认回滚到第 ${versionNo} 版？回滚会新增一个版本，不会删除历史。`)) return
    const saved = await rollbackRemote(selected.id, versionNo)
    if (!saved) {
      setError('回滚失败')
      return
    }
    setError('')
    setNotice(`已回滚到第 ${versionNo} 版内容，并记为第 ${saved.currentVersionNo ?? '?'} 版。`)
    setPreview(null)
    await reload()
  }

  function renderList(items: PromptTemplate[]) {
    return (
      <ul style={{ listStyle: 'none', padding: 0 }}>
        {items.map((row) => {
          const badge = usageLabel(row)
          return (
            <li key={row.id}>
              <button type="button" onClick={() => setSelectedId(row.id)} style={listBtnStyle(row.id === selected?.id)}>
                <div style={{ fontWeight: 600 }}>{displayTitle(row)}</div>
                {badge ? <div style={{ fontSize: 12, color: '#64748b', marginTop: 2 }}>{badge}</div> : null}
              </button>
            </li>
          )
        })}
      </ul>
    )
  }

  return (
    <div style={{ display: 'grid', gridTemplateColumns: '300px 1fr', gap: 16, padding: 16 }}>
      <aside>
        <h2 style={{ marginTop: 0 }}>提示词模板</h2>
        <p style={{ color: '#64748b', fontSize: 13 }}>
          在这里维护实际生成用的提示词。保存后立即生效；可查看历史并回滚。
        </p>
        {loading ? <p>加载中…</p> : null}
        {error ? <p style={{ color: '#b91c1c', fontSize: 13 }}>{error}</p> : null}
        <h3>在用</h3>
        {renderList(activeScenes)}
        <h3>学习方式</h3>
        {renderList(learning)}
        <h3>未使用</h3>
        {renderList(unusedScenes)}
      </aside>
      <section>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12 }}>
          <div style={{ flex: 1 }}>
            <label style={{ display: 'block', fontSize: 13, color: '#64748b', marginBottom: 4 }}>标题</label>
            <input
              value={draftTitle}
              onChange={(e) => setDraftTitle(e.target.value)}
              style={{ width: '100%', fontSize: 16, fontWeight: 600, color: '#0f172a' }}
            />
          </div>
          <button type="button" onClick={() => void onSave()}>
            保存
          </button>
        </div>
        <p style={{ color: '#64748b', fontSize: 13 }}>
          内部键 {selected?.key ?? '-'} · 来源{' '}
          {selected?.bodySource === 'managed' ? '后管已维护' : '尚未人工保存（展示当前实际生效正文）'}
          {selected?.currentVersionNo ? ` · 当前版本 v${selected.currentVersionNo}` : ''}
        </p>
        <textarea
          value={draftBody}
          onChange={(e) => setDraftBody(e.target.value)}
          rows={18}
          style={{ width: '100%', fontFamily: 'ui-monospace, SFMono-Regular, Menlo, monospace', fontSize: 13, color: '#0f172a' }}
        />
        {notice ? <p style={{ color: '#166534' }}>{notice}</p> : null}

        <h3>历史版本</h3>
        {versions.length === 0 ? (
          <p style={{ color: '#64748b', fontSize: 13 }}>还没有保存过版本。第一次保存后会出现在这里。</p>
        ) : (
          <ul style={{ listStyle: 'none', padding: 0 }}>
            {versions.map((ver) => (
              <li
                key={ver.versionId}
                style={{
                  border: '1px solid #e2e8f0',
                  borderRadius: 8,
                  padding: 10,
                  marginBottom: 8,
                  background: '#fff',
                  color: '#0f172a',
                }}
              >
                <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, alignItems: 'center' }}>
                  <div>
                    <strong>v{ver.versionNo}</strong>{' '}
                    <span style={{ color: '#64748b', fontSize: 13 }}>
                      {ver.source === 'rollback'
                        ? `回滚自 v${ver.rolledBackFromVersionNo ?? '?'}`
                        : ver.source === 'seed'
                          ? '种子'
                          : '保存'}{' '}
                      · {new Date(ver.createdAt).toLocaleString('zh-CN', { hour12: false })}
                    </span>
                  </div>
                  <div style={{ display: 'flex', gap: 8 }}>
                    <button type="button" onClick={() => setPreview(ver)} style={{ color: '#0f172a', background: '#f1f5f9' }}>
                      查看
                    </button>
                    <button type="button" onClick={() => void onRollback(ver.versionNo)} style={{ color: '#0f172a', background: '#f1f5f9' }}>
                      回滚为当前
                    </button>
                  </div>
                </div>
              </li>
            ))}
          </ul>
        )}

        {preview ? (
          <div style={{ marginTop: 12, border: '1px solid #cbd5e1', borderRadius: 8, padding: 12, background: '#f8fafc' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <h4 style={{ margin: 0 }}>
                查看 v{preview.versionNo} · {preview.title}
              </h4>
              <button type="button" onClick={() => setPreview(null)} style={{ color: '#0f172a', background: '#e2e8f0' }}>
                关闭
              </button>
            </div>
            <pre style={{ whiteSpace: 'pre-wrap', fontSize: 12, color: '#0f172a' }}>{preview.body}</pre>
          </div>
        ) : null}
      </section>
    </div>
  )
}
