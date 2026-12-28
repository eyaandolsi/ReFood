import { Link } from 'react-router-dom'
import { CalendarDays, ChefHat, Clock, Heart, MapPin, MessageCircle, Users } from 'lucide-react'
import { Badge, Photo, dinars, fmt, fmtJour, relatif, typo } from './ui.jsx'
import { DIFFICULTES, TYPES_EVENT_LIBELLES, TYPES_OFFRE } from '../constants.js'

// Cartes utilisées à la fois sur l'accueil et dans les listes. children : boutons d'action.

export function CarteOffre({ o, children }) {
  return (
    <article className="card">
      <Link to={`/offres/${o.id}`} className="thumb" tabIndex={-1} aria-hidden="true"><Photo src={o.urlImage} />{o.aSauverVite && <span className="urgent">À sauver vite</span>}</Link>
      <div className="row"><Badge value={o.statutOffre} /><Badge label={TYPES_OFFRE[o.typeOffre]} />{o.categorie?.nom && <span className="muted petit">{o.categorie.nom}</span>}</div>
      <h3><Link to={`/offres/${o.id}`}>{typo(o.titre)}</Link></h3>
      <p className="extrait">{o.description}</p>
      <p className="infos">{o.prix != null && <span><b>{dinars(o.prix)}</b> l'unité</span>}<span><b>{o.quantite}</b> disponibles</span>
        {o.dateExpiration && <span className={o.aSauverVite ? 'chaud' : undefined} title={fmt(o.dateExpiration)}><Clock size={15} aria-hidden="true" />{new Date(o.dateExpiration) < new Date() ? 'expirée' : `expire ${relatif(o.dateExpiration)}`}</span>}</p>
      {children && <div className="row actions">{children}</div>}
    </article>
  )
}

export function CarteEvenement({ e, children }) {
  return (
    <article className="card">
      <Link to={`/evenements/${e.id}`} className="thumb" tabIndex={-1} aria-hidden="true"><Photo src={e.urlImage} /></Link>
      <div className="row"><Badge value={e.statut} /><Badge label={TYPES_EVENT_LIBELLES[e.type] ?? e.type} /></div>
      <h3><Link to={`/evenements/${e.id}`}>{typo(e.titre)}</Link></h3>
      <p className="infos colonne">
        <span><CalendarDays size={15} aria-hidden="true" />{fmt(e.dateDebut)}</span>
        <span><MapPin size={15} aria-hidden="true" />{e.lieu}</span>
        <span><Users size={15} aria-hidden="true" />{e.placesRestantes > 0 ? `${e.placesRestantes} places sur ${e.capacite}` : 'Complet'}{e.enAttente > 0 && `, ${e.enAttente} en attente`}</span>
      </p>
      {children && <div className="row actions">{children}</div>}
    </article>
  )
}

export function CarteArticle({ a, children }) {
  return (
    <article className="card">
      <Link to={`/blog/${a.id}`} className="thumb" tabIndex={-1} aria-hidden="true"><Photo src={a.urlImage} /></Link>
      <div className="row">{a.statut !== 'PUBLIE' && <Badge value={a.statut} />}<span className="muted petit">{a.categorieNom}</span></div>
      <h3><Link to={`/blog/${a.id}`}>{typo(a.titre)}</Link></h3>
      <p className="extrait">{a.contenu}</p>
      <p className="infos"><span title={fmtJour(a.creeLe)}><Clock size={15} aria-hidden="true" />{a.tempsLecture} min</span><span><Heart size={15} aria-hidden="true" />{a.nbLikes}</span><span><MessageCircle size={15} aria-hidden="true" />{a.nbCommentaires}</span></p>
      {children && <div className="row actions">{children}</div>}
    </article>
  )
}

export function CarteRecette({ r, score, children }) {
  return (
    <article className="card">
      <Link to={`/recettes/${r.id}`} className="thumb" tabIndex={-1} aria-hidden="true"><Photo src={r.urlImage} />{score != null && <span className="score">{score} % chez vous</span>}</Link>
      <h3><Link to={`/recettes/${r.id}`}>{r.titre}</Link></h3>
      <p className="infos"><span><Clock size={15} aria-hidden="true" />{r.tempsPreparation} min</span><span><ChefHat size={15} aria-hidden="true" />{DIFFICULTES[r.difficulte]}</span><span>{r.ingredients?.length ?? 0} ingrédients</span></p>
      {children && <div className="row actions">{children}</div>}
    </article>
  )
}
