import { useCallback, useEffect, useRef, useState } from 'react'
import { STATUTS } from '../constants.js'
import { hasRole, isLoggedIn, login } from '../auth.js'

export const asList = (d) => (Array.isArray(d) ? d : d?.content ?? [])

// ---------- Dates ----------
// "2026-12-30T20:00" (datetime-local) -> "2026-12-30T20:00:00" (attendu par le backend)
export const toIso = (s) => (s && s.length === 16 ? `${s}:00` : s)
export const fmt = (d) => (d ? new Date(d).toLocaleString('fr-FR', { weekday: 'short', day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' }) : '')
export const fmtJour = (d) => (d ? new Date(d).toLocaleDateString('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' }) : '')

// « dans 2 jours », « il y a 3 heures »...
export function relatif(d) {
  const minutes = Math.round((new Date(d) - Date.now()) / 60000)
  const rtf = new Intl.RelativeTimeFormat('fr', { numeric: 'auto' })
  if (Math.abs(minutes) < 60) return rtf.format(minutes, 'minute')
  if (Math.abs(minutes) < 48 * 60) return rtf.format(Math.round(minutes / 60), 'hour')
  return rtf.format(Math.round(minutes / 1440), 'day')
}

// 2.4 -> « 2,400 DT »
export const dinars = (n) => (n == null ? '' : `${Number(n).toLocaleString('fr-FR', { minimumFractionDigits: 3, maximumFractionDigits: 3 })}\u00a0DT`)

// Espaces insécables du français : « mot », « ? », « : » ne sont pas séparés en fin de ligne
export const typo = (s) => (s ?? '').replace(/ ([:;!?»%])/g, '\u00a0$1').replace(/« /g, '«\u00a0')

// ---------- Erreurs et messages ----------
// Message lisible pour une erreur backend (formats des handlers de MS01, MS04, MS05...)
export const errMsg = (e) => {
  const s = e.response?.status
  if (!e.response) return 'Le serveur ne répond pas. Vérifiez votre connexion, puis réessayez.'
  if (s === 401) return 'Vous devez vous connecter pour effectuer cette action.'
  if (s === 403) return 'Accès refusé : votre rôle ne permet pas cette action.'
  if (s === 503) return 'Ce service est momentanément arrêté. Réessayez dans une minute.'
  const d = e.response.data
  if (d?.errors) return Object.values(d.errors).join(', ')
  if (d?.erreurs) return Object.values(d.erreurs).join(', ')
  if (d?.details?.length) return d.details.join(', ')
  return d?.message || d?.detail || e.message // detail : Problem Details (MS02, MS03)
}

// Petit message en bas de l'écran : toast('Offre publiée')
let montrerToast = () => {}
export const toast = (texte, ton = 'ok') => montrerToast({ texte, ton, id: Date.now() })

// Fenêtre de confirmation ou petit formulaire, à la place de confirm() et prompt()
let ouvrirDialogue = () => Promise.resolve(null)
export const confirmer = (titre, bouton = 'Confirmer') => ouvrirDialogue({ titre, bouton, fields: [] })
export const demander = (titre, fields, bouton = 'Valider') => ouvrirDialogue({ titre, bouton, fields })

// Placé une seule fois dans App.jsx
export function Messages() {
  const [message, setMessage] = useState(null)
  const [dialogue, setDialogue] = useState(null)
  const ref = useRef(null)
  montrerToast = setMessage
  ouvrirDialogue = (d) => new Promise((resolve) => { setDialogue({ ...d, resolve }) })
  useEffect(() => {
    if (!message) return undefined
    const t = setTimeout(() => setMessage(null), 5000)
    return () => clearTimeout(t)
  }, [message])
  useEffect(() => { if (dialogue) ref.current?.showModal() }, [dialogue])
  const finir = (valeur) => { dialogue?.resolve(valeur); setDialogue(null) }
  return (
    <>
      <div aria-live="polite">{message && <div className={`toast ${message.ton}`} key={message.id}>{message.texte}</div>}</div>
      {dialogue && (
        <dialog ref={ref} className="dialogue" onCancel={() => finir(null)} aria-label={dialogue.titre}>
          <h2>{dialogue.titre}</h2>
          <Form fields={dialogue.fields} submit={dialogue.bouton} onSubmit={finir} annuler={() => finir(null)} />
        </dialog>
      )}
    </>
  )
}

// ---------- Données ----------
// Charge des données et gère loading / erreur / rechargement. enabled=false : n'appelle pas l'API.
export function useApi(fn, deps = [], enabled = true) {
  const [data, setData] = useState(null)
  const [error, setError] = useState(null)
  const [loading, setLoading] = useState(enabled)
  const load = useCallback(() => {
    if (!enabled) { setData(null); setLoading(false); return }
    setLoading(true); setError(null)
    fn().then((r) => setData(r.data)).catch((e) => { if (e.code !== 'ERR_CANCELED') setError(errMsg(e)) }).finally(() => setLoading(false))
  }, [...deps, enabled])
  useEffect(load, [load])
  return { data, error, loading, reload: load }
}

// Exécute une action métier ; affiche l'erreur du backend (ex : 409 « quantité insuffisante »)
export async function run(promise, then, succes) {
  try {
    const r = await promise
    if (succes) toast(succes)
    then?.(r)
  } catch (e) {
    if (e.response?.status === 401 && !isLoggedIn()) { login(); return }
    if (e.code !== 'ERR_CANCELED') toast(errMsg(e), 'erreur')
  }
}

// ---------- Affichage ----------
export function State({ loading, error, empty, vide = 'Rien à afficher pour le moment.', reload, children }) {
  if (loading && (empty || empty === undefined)) return <div className="grid" role="status" aria-label="Chargement">{[1, 2, 3].map((i) => <div key={i} className="card fantome" />)}</div>
  if (error) return <div className="etat"><p className="error">{error}</p>{reload && <button className="btn alt petit" onClick={reload}>Réessayer</button>}</div>
  if (empty) return <div className="etat"><p>{vide}</p></div>
  return children
}

export function Badge({ value, label }) {
  const [text, tone] = STATUTS[value] || [label || value, 'off']
  return <span className={`badge ${tone}`}>{label || text}</span>
}

const PAR_DEFAUT = '/images/defaut.svg'
export const Photo = ({ src, alt = '' }) => (
  <img src={src || PAR_DEFAUT} alt={alt} loading="lazy" onError={(e) => { if (!e.currentTarget.src.endsWith(PAR_DEFAUT)) e.currentTarget.src = PAR_DEFAUT }} />
)

// Formulaire générique : fields = [{ name, label, type, options, required, min, valeur }]
// options : liste de chaînes ou de { value, label }
export function Form({ fields, onSubmit, submit = 'Enregistrer', annuler }) {
  const depart = Object.fromEntries(fields.filter((f) => f.valeur != null).map((f) => [f.name, String(f.valeur)]))
  const [v, setV] = useState(depart)
  const set = (name, val) => setV({ ...v, [name]: val })
  return (
    <form className="form" onSubmit={(e) => { e.preventDefault(); onSubmit(v); setV(depart) }}>
      {fields.map((f) => {
        const props = { required: f.required, value: v[f.name] || '', onChange: (e) => set(f.name, e.target.value) }
        return (
          <label key={f.name} className={f.type === 'textarea' ? 'large' : undefined}>{f.label}
            {f.options ? (
              <select {...props}>
                <option value="">Choisir…</option>
                {f.options.map((o) => {
                  const [val, lab] = typeof o === 'object' ? [o.value, o.label] : [o, o]
                  return <option key={val} value={val}>{lab}</option>
                })}
              </select>
            ) : f.type === 'textarea' ? <textarea rows={4} maxLength={f.max} {...props} />
              : <input type={f.type || 'text'} min={f.min} max={f.type === 'number' ? f.max : undefined} step={f.pas} placeholder={f.exemple} {...props} />}
          </label>)
      })}
      <div className="row actions">
        <button className="btn">{submit}</button>
        {annuler && <button type="button" className="btn alt" onClick={annuler}>Annuler</button>}
      </div>
    </form>
  )
}

// Champ commun aux formulaires : photo facultative
export const CHAMP_PHOTO = { name: 'urlImage', label: 'Photo (adresse, facultatif)', exemple: '/images/legumes.jpg ou https://…' }

export function PageHead({ title, sousTitre, children }) {
  return <div className="pagehead"><div><h1>{title}</h1>{sousTitre && <p className="muted">{sousTitre}</p>}</div>{children}</div>
}

// Protège une page : connexion obligatoire, puis rôle autorisé
export function RequireRole({ roles, children }) {
  useEffect(() => { if (!isLoggedIn()) login() }, [])
  if (!isLoggedIn()) return <p className="muted">Redirection vers la page de connexion…</p>
  if (roles && !hasRole(...roles)) return <p className="error">Accès refusé : cette page est réservée aux rôles {roles.join(', ')}.</p>
  return children
}
