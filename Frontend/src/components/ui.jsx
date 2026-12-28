import { useCallback, useEffect, useState } from 'react'
import { STATUTS } from '../constants.js'
import { hasRole, isLoggedIn, login } from '../auth.js'

export const asList = (d) => (Array.isArray(d) ? d : d?.content ?? [])

// "2026-12-30T20:00" (datetime-local) -> "2026-12-30T20:00:00" (attendu par le backend)
export const toIso = (s) => (s && s.length === 16 ? `${s}:00` : s)
export const fmt = (d) => (d ? new Date(d).toLocaleString('fr-FR') : '')

// Message lisible pour une erreur backend (formats des handlers de MS01, MS04, MS05...)
export const errMsg = (e) => {
  const s = e.response?.status
  if (s === 401) return 'Vous devez vous connecter pour effectuer cette action.'
  if (s === 403) return "Accès refusé : votre rôle ne permet pas cette action."
  const d = e.response?.data
  if (d?.errors) return Object.values(d.errors).join(', ')
  if (d?.message) return d.message
  if (d?.detail) return d.detail // Problem Details (MS02, MS03)
  if (d?.details?.length) return d.details.join(', ')
  if (d?.erreurs) return Object.values(d.erreurs).join(', ')
  return e.message
}

// Charge des données et gère loading / erreur / rechargement. enabled=false : n'appelle pas l'API.
export function useApi(fn, deps = [], enabled = true) {
  const [data, setData] = useState(null)
  const [error, setError] = useState(null)
  const [loading, setLoading] = useState(enabled)
  const load = useCallback(() => {
    if (!enabled) { setData(null); setLoading(false); return }
    setLoading(true); setError(null)
    fn().then((r) => setData(r.data)).catch((e) => setError(errMsg(e))).finally(() => setLoading(false))
  }, [...deps, enabled])
  useEffect(load, [load])
  return { data, error, loading, reload: load }
}

// Exécute une action métier ; affiche l'erreur du backend (ex : 409 « quantité insuffisante », 403 rôle insuffisant)
export async function run(promise, then) {
  try { const r = await promise; then?.(r) } catch (e) {
    if (e.response?.status === 401 && !isLoggedIn()) { login(); return }
    if (e.code === 'ERR_CANCELED') return
    alert(errMsg(e))
  }
}

export function State({ loading, error, empty, children }) {
  if (loading) return <p className="muted">Chargement…</p>
  if (error) return <p className="error">Erreur : {error}</p>
  if (empty) return <p className="muted">Rien à afficher pour le moment.</p>
  return children
}

export function Badge({ value, label }) {
  const [text, tone] = STATUTS[value] || [label || value, 'off']
  return <span className={`badge ${tone}`}>{label || text}</span>
}

// Formulaire générique : fields = [{ name, label, type, options, required, min }]
// options : liste de chaînes ou de { value, label }
export function Form({ fields, onSubmit, submit = 'Enregistrer' }) {
  const [v, setV] = useState({})
  const set = (name, val) => setV({ ...v, [name]: val })
  return (
    <form className="form" onSubmit={(e) => { e.preventDefault(); onSubmit(v); setV({}) }}>
      {fields.map((f) => (
        <label key={f.name}>{f.label}
          {f.options ? (
            <select required={f.required} value={v[f.name] || ''} onChange={(e) => set(f.name, e.target.value)}>
              <option value="">Choisir…</option>
              {f.options.map((o) => {
                const [val, lab] = typeof o === 'object' ? [o.value, o.label] : [o, o]
                return <option key={val} value={val}>{lab}</option>
              })}
            </select>
          ) : f.type === 'textarea' ? (
            <textarea required={f.required} value={v[f.name] || ''} onChange={(e) => set(f.name, e.target.value)} />
          ) : (
            <input type={f.type || 'text'} min={f.min} required={f.required} value={v[f.name] || ''} onChange={(e) => set(f.name, e.target.value)} />
          )}
        </label>
      ))}
      <button className="btn">{submit}</button>
    </form>
  )
}

export function PageHead({ title, children }) {
  return <div className="pagehead"><h1>{title}</h1>{children}</div>
}

// Protège une page : connexion obligatoire, puis rôle autorisé
export function RequireRole({ roles, children }) {
  useEffect(() => { if (!isLoggedIn()) login() }, [])
  if (!isLoggedIn()) return <p className="muted">Redirection vers la page de connexion…</p>
  if (roles && !hasRole(...roles)) return <p className="error">Accès refusé : cette page est réservée aux rôles {roles.join(', ')}.</p>
  return children
}
