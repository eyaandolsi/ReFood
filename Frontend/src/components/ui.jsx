import { useCallback, useEffect, useState } from 'react'
import { NavLink, Outlet } from 'react-router-dom'
import { STATUTS } from '../constants.js'

export const asList = (d) => (Array.isArray(d) ? d : d?.content ?? [])

// Charge des données et gère loading / erreur / rechargement
export function useApi(fn, deps = []) {
  const [data, setData] = useState(null)
  const [error, setError] = useState(null)
  const [loading, setLoading] = useState(true)
  const load = useCallback(() => {
    setLoading(true); setError(null)
    fn().then((r) => setData(r.data)).catch((e) => setError(e.response?.data?.message || e.message)).finally(() => setLoading(false))
  }, deps)
  useEffect(load, [load])
  return { data, error, loading, reload: load }
}

// Exécute une action métier ; affiche l'erreur du backend (ex : 409 « quantité insuffisante »)
export async function run(promise, then) {
  try { await promise; then?.() } catch (e) { alert(e.response?.data?.message || e.message) }
}

export function State({ loading, error, empty, children }) {
  if (loading) return <p className="muted">Chargement…</p>
  if (error) return <p className="error">Erreur : {error}. Vérifiez que le gateway (port 9000) est démarré.</p>
  if (empty) return <p className="muted">Rien à afficher pour le moment.</p>
  return children
}

export function Badge({ value, label }) {
  const [text, tone] = STATUTS[value] || [label || value, 'off']
  return <span className={`badge ${tone}`}>{label || text}</span>
}

// Formulaire générique : fields = [{ name, label, type, options, required }]
export function Form({ fields, onSubmit, submit = 'Enregistrer' }) {
  const [v, setV] = useState({})
  return (
    <form className="form" onSubmit={(e) => { e.preventDefault(); onSubmit(v); setV({}) }}>
      {fields.map((f) => (
        <label key={f.name}>{f.label}
          {f.options ? (
            <select required={f.required} value={v[f.name] || ''} onChange={(e) => setV({ ...v, [f.name]: e.target.value })}>
              <option value="">Choisir…</option>
              {f.options.map((o) => <option key={o} value={o}>{o}</option>)}
            </select>
          ) : f.type === 'textarea' ? (
            <textarea required={f.required} value={v[f.name] || ''} onChange={(e) => setV({ ...v, [f.name]: e.target.value })} />
          ) : (
            <input type={f.type || 'text'} required={f.required} value={v[f.name] || ''} onChange={(e) => setV({ ...v, [f.name]: e.target.value })} />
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

const LINKS = [['/', 'Accueil'], ['/offres', 'Offres'], ['/dons', 'Dons'], ['/evenements', 'Événements'], ['/blog', 'Blog'], ['/recettes', 'Recettes'], ['/intelligence', 'Intelligence']]

export function Layout() {
  return (
    <>
      <header className="nav">
        <span className="logo">ReFood</span>
        <nav>{LINKS.map(([to, t]) => <NavLink key={to} to={to} end={to === '/'}>{t}</NavLink>)}</nav>
      </header>
      <main className="wrap"><Outlet /></main>
      <footer className="foot">ReFood · Moins de gaspillage, plus de solidarité</footer>
    </>
  )
}
