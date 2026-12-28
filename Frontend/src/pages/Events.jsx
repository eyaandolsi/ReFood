import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, CalendarDays, MapPin, Users } from 'lucide-react'
import { eventsApi, donationsApi } from '../api'
import { useApi, asList, run, State, Badge, Form, PageHead, Photo, toIso, fmt, confirmer, CHAMP_PHOTO } from '../components/ui.jsx'
import { CarteEvenement } from '../components/Cartes.jsx'
import { TYPES_EVENT, TYPES_EVENT_LIBELLES } from '../constants.js'
import { hasRole, isLoggedIn, login, username } from '../auth.js'
import { useMyAssociation } from '../hooks.js'

// Bouton d'inscription : la place dépend de l'état de l'événement et de l'inscription de l'utilisateur
function Inscription({ e, reload }) {
  const me = username()
  const mienne = (e.inscriptions || []).find((i) => i.participantId === me && i.statut !== 'ANNULEE')
  if (!['OUVERT', 'COMPLET'].includes(e.statut)) return null
  if (!isLoggedIn()) return <button className="btn petit" onClick={login}>Se connecter pour participer</button>
  if (mienne) {
    const attente = (e.inscriptions || []).filter((i) => i.statut === 'EN_ATTENTE').sort((a, b) => new Date(a.dateInscription) - new Date(b.dateInscription))
    const rang = attente.findIndex((i) => i.participantId === me) + 1
    return (
      <>
        <Badge value={mienne.statut === 'INSCRIT' ? 'ACCEPTE' : 'DEMANDE'} label={rang ? `En attente, n° ${rang}` : 'Vous êtes inscrit'} />
        <button className="lien danger" onClick={async () => { if (await confirmer('Annuler votre inscription ?', "Annuler l'inscription")) run(eventsApi.unregister(e.id, me), reload, 'Inscription annulée') }}>Se désinscrire</button>
      </>)
  }
  const complet = e.placesRestantes === 0
  return <button className="btn petit" onClick={() => run(eventsApi.register(e.id, me), reload, complet ? "Vous êtes sur la liste d'attente" : 'Inscription enregistrée')}>{complet ? "Rejoindre la liste d'attente" : 'Participer'}</button>
}

function Gestion({ e, reload }) {
  const action = async (nom, question, succes) => { if (!question || await confirmer(question)) run(eventsApi.action(e.id, nom), reload, succes) }
  if (!hasRole('ASSOCIATION', 'ADMIN')) return null
  return (
    <>
      {e.statut === 'BROUILLON' && <button className="btn petit" onClick={() => action('publish', null, 'Événement publié')}>Publier</button>}
      {['OUVERT', 'COMPLET'].includes(e.statut) && <button className="lien" onClick={() => action('close', 'Clôturer cet événement ?', 'Événement clôturé')}>Clôturer</button>}
      {['OUVERT', 'COMPLET'].includes(e.statut) && <button className="lien danger" onClick={() => action('cancel', 'Annuler cet événement pour tous les inscrits ?', 'Événement annulé')}>Annuler</button>}
    </>)
}

export default function Events() {
  const api = useApi(eventsApi.list, [])
  const canManage = hasRole('ASSOCIATION', 'ADMIN')
  const my = useMyAssociation(hasRole('ASSOCIATION'))
  const [open, setOpen] = useState(false)
  const [type, setType] = useState('')
  const [q, setQ] = useState('')
  const [passes, setPasses] = useState(false)
  // Les brouillons ne sont montrés qu'aux organisateurs
  const items = asList(api.data).filter((e) => (canManage || e.statut !== 'BROUILLON') && (!type || e.type === type)
    && `${e.titre} ${e.lieu}`.toLowerCase().includes(q.toLowerCase())
    && (passes || (new Date(e.dateFin) > new Date() && !['ANNULE', 'TERMINE'].includes(e.statut))))
    .sort((a, b) => new Date(a.dateDebut) - new Date(b.dateDebut))
  const creer = (d) => run(eventsApi.create({
    titre: d.titre, type: d.type, lieu: d.lieu, capacite: +d.capacite, description: d.description, urlImage: d.urlImage || null,
    dateDebut: toIso(d.dateDebut), dateFin: toIso(d.dateFin), organisateurId: username(), associationId: my.assocId ?? null,
  }), () => { setOpen(false); api.reload() }, 'Brouillon créé : publiez-le quand il est prêt')

  return (
    <>
      <PageHead title="Événements solidaires" sousTitre="Collectes, ateliers et distributions près de chez vous">
        {canManage && <button className="btn" aria-expanded={open} onClick={() => setOpen(!open)}>{open ? 'Fermer' : 'Créer un événement'}</button>}
      </PageHead>
      {open && canManage && (
        <div className="panneau"><h2>Nouvel événement</h2><Form submit="Créer le brouillon" onSubmit={creer}
          fields={[
            { name: 'titre', label: 'Titre', required: true },
            { name: 'type', label: 'Type', options: TYPES_EVENT.map((t) => ({ value: t, label: TYPES_EVENT_LIBELLES[t] })), required: true },
            { name: 'lieu', label: 'Lieu', required: true }, { name: 'capacite', label: 'Nombre de places', type: 'number', min: 1, required: true },
            { name: 'dateDebut', label: 'Début', type: 'datetime-local', required: true }, { name: 'dateFin', label: 'Fin', type: 'datetime-local', required: true },
            CHAMP_PHOTO, { name: 'description', label: 'Description (255 caractères maximum)', type: 'textarea', max: 255 },
          ]} /></div>
      )}
      <div className="filtres">
        <input type="search" aria-label="Rechercher un événement ou une ville" placeholder="Titre ou ville" value={q} onChange={(e) => setQ(e.target.value)} />
        <select aria-label="Type" value={type} onChange={(e) => setType(e.target.value)}><option value="">Tous les types</option>{TYPES_EVENT.map((t) => <option key={t} value={t}>{TYPES_EVENT_LIBELLES[t]}</option>)}</select>
        <label className="case"><input type="checkbox" checked={passes} onChange={(e) => setPasses(e.target.checked)} />Avec passés et annulés</label>
      </div>
      <State {...api} empty={!items.length} vide="Aucun événement à venir ne correspond.">
        <div className="grid">{items.map((e) => <CarteEvenement key={e.id} e={e}><Inscription e={e} reload={api.reload} /><Gestion e={e} reload={api.reload} /></CarteEvenement>)}</div>
      </State>
    </>
  )
}

export function EventDetail() {
  const { id } = useParams()
  const api = useApi(() => eventsApi.get(id), [id])
  const annuaire = useApi(donationsApi.annuaire, [])
  const e = api.data
  if (!e) return <State {...api} empty={false}><p className="muted">Chargement…</p></State>
  const asso = asList(annuaire.data).find((a) => a.id === e.associationId)
  const inscrits = e.capacite - e.placesRestantes
  return (
    <article className="lecture">
      <Link to="/evenements" className="retour"><ArrowLeft size={16} aria-hidden="true" />Tous les événements</Link>
      <div className="couverture"><Photo src={e.urlImage} /></div>
      <div className="row"><Badge value={e.statut} /><Badge label={TYPES_EVENT_LIBELLES[e.type] ?? e.type} /></div>
      <h1>{e.titre}</h1>
      <p className="infos colonne grand">
        <span><CalendarDays size={18} aria-hidden="true" />{fmt(e.dateDebut)} à {new Date(e.dateFin).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' })}</span>
        <span><MapPin size={18} aria-hidden="true" />{e.lieu}</span>
        {asso && <span><Users size={18} aria-hidden="true" />Organisé par {asso.nom}</span>}
      </p>
      <div className="texte"><p>{e.description}</p></div>
      <div><progress max={e.capacite} value={inscrits} aria-label="Places prises" /><p className="muted">{inscrits} places prises sur {e.capacite}{e.enAttente > 0 && `, ${e.enAttente} en attente`}</p></div>
      <div className="row"><Inscription e={e} reload={api.reload} /><Gestion e={e} reload={api.reload} /></div>
      {e.placesRestantes === 0 && <p className="muted">Quand une place se libère, elle est donnée automatiquement à la première personne de la liste d'attente.</p>}
    </article>
  )
}
