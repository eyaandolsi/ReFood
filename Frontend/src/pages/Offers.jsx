import { useState } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { ArrowLeft, Clock, Package, Store, Tag } from 'lucide-react'
import { offersApi, donationsApi } from '../api'
import { useApi, asList, run, State, Badge, Form, PageHead, Photo, dinars, fmt, relatif, toIso, confirmer, demander, toast, CHAMP_PHOTO } from '../components/ui.jsx'
import { CarteOffre } from '../components/Cartes.jsx'
import { TYPES_OFFRE } from '../constants.js'
import { hasRole, isLoggedIn, login, username } from '../auth.js'
import { useMyAssociation } from '../hooks.js'

// Une association demande un don (MS04 réserve ensuite le stock dans MS01)
async function demanderDon(o, my, maj) {
  if (!my.assocId) return toast("Choisissez d'abord votre association dans « Besoins & dons ».", 'erreur')
  const d = await demander(`Demander « ${o.titre} »`, [{ name: 'quantite', label: `Quantité (${o.quantite} disponibles)`, type: 'number', min: 1, max: o.quantite, valeur: 1, required: true }], 'Envoyer la demande')
  if (d) run(donationsApi.create({ offreId: o.id, associationId: my.assocId, quantite: +d.quantite }), maj, 'Demande envoyée au commerçant')
  return undefined
}

export default function Offers() {
  const offres = useApi(offersApi.list, [])
  const cats = useApi(offersApi.categories, [])
  const isMerchant = hasRole('COMMERCANT', 'ADMIN')
  const isAssoc = hasRole('ASSOCIATION')
  const my = useMyAssociation(isAssoc)
  const [params, setParams] = useSearchParams() // les filtres sont dans l'adresse : le lien peut être partagé
  const [open, setOpen] = useState(false)
  const filtre = (cle) => params.get(cle) || ''
  const setFiltre = (cle, val) => { const p = new URLSearchParams(params); if (val) p.set(cle, val); else p.delete(cle); setParams(p, { replace: true }) }

  const q = filtre('q').toLowerCase()
  const items = asList(offres.data).filter((o) => (`${o.titre} ${o.description}`.toLowerCase().includes(q))
    && (!filtre('type') || o.typeOffre === filtre('type'))
    && (!filtre('categorie') || String(o.categorie?.id) === filtre('categorie'))
    && (!filtre('vite') || o.aSauverVite)
    && (filtre('toutes') || o.statutOffre === 'DISPONIBLE')
    && (!filtre('miennes') || o.commercantId === username()))
    .sort((a, b) => new Date(a.dateExpiration ?? '2999-01-01') - new Date(b.dateExpiration ?? '2999-01-01'))

  const supprimer = async (o) => { if (await confirmer(`Supprimer l'offre « ${o.titre} » ?`, 'Supprimer')) run(offersApi.remove(o.id), offres.reload, 'Offre supprimée') }
  const publier = (d) => run(offersApi.create({
    titre: d.titre, description: d.description, quantite: +d.quantite, dateExpiration: toIso(d.dateExpiration), urlImage: d.urlImage || null, prix: d.typeOffre === 'OFFRE_PAYANTE' && d.prix ? +d.prix : null,
    typeOffre: d.typeOffre, statutOffre: 'DISPONIBLE', categorieId: d.categorieId ? +d.categorieId : null,
  }), () => { setOpen(false); offres.reload() }, 'Offre publiée')
  const Case = ({ cle, children }) => <label className="case"><input type="checkbox" checked={!!filtre(cle)} onChange={(e) => setFiltre(cle, e.target.checked ? '1' : '')} />{children}</label>

  return (
    <>
      <PageHead title="Offres" sousTitre="Les plus urgentes en premier">
        {isMerchant && <button className="btn" aria-expanded={open} onClick={() => setOpen(!open)}>{open ? 'Fermer' : 'Publier une offre'}</button>}
      </PageHead>
      {open && isMerchant && (
        <div className="panneau"><h2>Nouvelle offre</h2><Form submit="Publier" onSubmit={publier}
          fields={[
            { name: 'titre', label: 'Titre', required: true },
            { name: 'quantite', label: 'Quantité', type: 'number', min: 1, required: true },
            { name: 'dateExpiration', label: "Date d'expiration", type: 'datetime-local', required: true },
            { name: 'typeOffre', label: 'Type', options: Object.keys(TYPES_OFFRE).map((k) => ({ value: k, label: TYPES_OFFRE[k] })), required: true },
            { name: 'prix', label: 'Prix unitaire en DT (offre payante)', type: 'number', min: 0.1, pas: 0.1 },
            { name: 'categorieId', label: 'Catégorie', options: asList(cats.data).map((c) => ({ value: c.id, label: c.nom })) },
            CHAMP_PHOTO,
            { name: 'description', label: 'Description (255 caractères maximum)', type: 'textarea', max: 255, required: true },
          ]} /></div>
      )}
      <div className="filtres">
        <input type="search" aria-label="Rechercher une offre" placeholder="Rechercher" value={filtre('q')} onChange={(e) => setFiltre('q', e.target.value)} />
        <select aria-label="Catégorie" value={filtre('categorie')} onChange={(e) => setFiltre('categorie', e.target.value)}>
          <option value="">Toutes les catégories</option>{asList(cats.data).map((c) => <option key={c.id} value={c.id}>{c.nom}</option>)}</select>
        <select aria-label="Type" value={filtre('type')} onChange={(e) => setFiltre('type', e.target.value)}>
          <option value="">Gratuites et payantes</option>{Object.entries(TYPES_OFFRE).map(([k, l]) => <option key={k} value={k}>{l}s</option>)}</select>
        <Case cle="vite">À sauver vite</Case>
        <Case cle="toutes">Avec réservées et expirées</Case>
        {isMerchant && <Case cle="miennes">Mes offres</Case>}
      </div>
      <State {...offres} empty={!items.length} vide="Aucune offre ne correspond à votre recherche.">
        <div className="grid">{items.map((o) => {
          const aDonner = o.typeOffre === 'OFFRE_GRATUITE' && o.statutOffre === 'DISPONIBLE'
          return (
            <CarteOffre key={o.id} o={o}>
              {isAssoc && aDonner && <button className="btn petit" onClick={() => demanderDon(o, my, offres.reload)}>Demander ce don</button>}
              {hasRole('CITOYEN') && o.typeOffre === 'OFFRE_PAYANTE' && o.statutOffre === 'DISPONIBLE' && <Link className="btn petit" to={`/offres/${o.id}`}>Commander</Link>}
              {!isLoggedIn() && aDonner && <button className="btn alt petit" onClick={login}>Se connecter pour demander</button>}
              {isMerchant && (hasRole('ADMIN') || o.commercantId === username()) && <button className="lien danger" onClick={() => supprimer(o)}>Supprimer</button>}
            </CarteOffre>)
        })}</div>
      </State>
    </>
  )
}

// Bloc d'action de la page d'une offre : commander (citoyen), demander le don (association), fixer le prix (commerçant)
function ActionOffre({ o, maj }) {
  const navigate = useNavigate()
  const my = useMyAssociation(hasRole('ASSOCIATION'))
  const [quantite, setQuantite] = useState(1)
  const payante = o.typeOffre === 'OFFRE_PAYANTE'
  const vendeur = hasRole('ADMIN') || (hasRole('COMMERCANT') && o.commercantId === username())
  const fixerPrix = async () => {
    const d = await demander('Fixer le prix', [{ name: 'prix', label: 'Prix unitaire en DT', type: 'number', min: 0.1, pas: 0.1, valeur: o.prix, required: true }], 'Enregistrer')
    if (d) run(offersApi.update(o.id, { titre: o.titre, description: o.description, quantite: o.quantite, prix: +d.prix }), maj, 'Prix enregistré')
  }
  const commander = (e) => {
    e.preventDefault()
    run(offersApi.commander(o.id, quantite), () => navigate('/commandes'), 'Commande envoyée au commerçant')
  }
  if (o.statutOffre !== 'DISPONIBLE') return <p>Cette offre n'est plus disponible.</p>
  if (vendeur) return payante ? <button className="btn" onClick={fixerPrix}>{o.prix == null ? 'Fixer le prix' : 'Changer le prix'}</button> : <p>Les associations peuvent demander ce don. Vous traitez leurs demandes dans <Link to="/dons">Dons</Link>.</p>
  if (!isLoggedIn()) return <><p>{payante ? 'Connectez-vous avec un compte citoyen pour commander.' : 'Ce don est réservé aux associations vérifiées.'}</p><button className="btn" onClick={login}>Se connecter</button></>
  if (!payante) return hasRole('ASSOCIATION')
    ? <button className="btn" onClick={() => demanderDon(o, my, maj)}>Demander ce don</button>
    : <><p>Ce don est réservé aux associations, qui le redistribuent.</p><Link className="btn alt" to="/offres?type=OFFRE_PAYANTE">Voir les offres à commander</Link></>
  if (!hasRole('CITOYEN')) return <p>La commande est réservée aux comptes citoyens.</p>
  if (o.prix == null) return <p>Le commerçant n'a pas encore fixé le prix. Revenez un peu plus tard.</p>
  return (
    <form className="form" onSubmit={commander}>
      <label>Quantité ({o.quantite} disponibles)<input type="number" min={1} max={o.quantite} required value={quantite} onChange={(e) => setQuantite(e.target.value)} /></label>
      <p className="total">Total <b>{dinars(o.prix * (quantite || 0))}</b></p>
      <button className="btn">Commander</button>
      <p className="muted petit">Paiement sur place, au retrait. Vous pouvez annuler tant que le commerçant n'a pas confirmé.</p>
    </form>
  )
}

export function OfferDetail() {
  const { id } = useParams()
  const api = useApi(() => offersApi.get(id), [id])
  const o = api.data
  if (!o) return <State {...api} empty={false}><p className="muted">Chargement…</p></State>
  return (
    <article className="lecture">
      <Link to="/offres" className="retour"><ArrowLeft size={16} aria-hidden="true" />Toutes les offres</Link>
      <div className="couverture"><Photo src={o.urlImage} /></div>
      <div className="row"><Badge value={o.statutOffre} /><Badge label={TYPES_OFFRE[o.typeOffre]} />{o.aSauverVite && <Badge label="À sauver vite" />}</div>
      <h1>{o.titre}</h1>
      <p>{o.description}</p>
      <div className="deux">
        <section className="details"><h2>Détails</h2><p className="infos colonne">
          {o.prix != null && <span><Tag size={15} aria-hidden="true" />{dinars(o.prix)} l'unité</span>}
          <span><Package size={15} aria-hidden="true" />{o.quantite} disponibles{o.categorie?.nom && `, ${o.categorie.nom}`}</span>
          {o.dateExpiration && <span><Clock size={15} aria-hidden="true" />{fmt(o.dateExpiration)} ({relatif(o.dateExpiration)})</span>}
          {o.commercantId && <span><Store size={15} aria-hidden="true" />Proposée par {o.commercantId}</span>}</p></section>
        <section className="panneau"><h2>{hasRole('ADMIN', 'COMMERCANT') ? "Gérer l'offre" : o.typeOffre === 'OFFRE_PAYANTE' ? 'Commander' : 'Demander ce don'}</h2><ActionOffre o={o} maj={api.reload} /></section>
      </div>
    </article>
  )
}
