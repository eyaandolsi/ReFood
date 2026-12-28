import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { offersApi, donationsApi } from '../api'
import { useApi, asList, run, State, Form, PageHead, toIso, confirmer, demander, toast, CHAMP_PHOTO } from '../components/ui.jsx'
import { CarteOffre } from '../components/Cartes.jsx'
import { TYPES_OFFRE } from '../constants.js'
import { hasRole, isLoggedIn, login, username } from '../auth.js'
import { useMyAssociation } from '../hooks.js'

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

  const demanderDon = async (o) => {
    if (!my.assocId) return toast("Choisissez d'abord votre association dans « Besoins & dons ».", 'erreur')
    const d = await demander(`Demander « ${o.titre} »`, [{ name: 'quantite', label: `Quantité (${o.quantite} disponibles)`, type: 'number', min: 1, valeur: 1, required: true }], 'Envoyer la demande')
    if (d) run(donationsApi.create({ offreId: o.id, associationId: my.assocId, quantite: +d.quantite }), offres.reload, 'Demande envoyée au commerçant')
    return undefined
  }
  const supprimer = async (o) => { if (await confirmer(`Supprimer l'offre « ${o.titre} » ?`, 'Supprimer')) run(offersApi.remove(o.id), offres.reload, 'Offre supprimée') }
  const publier = (d) => run(offersApi.create({
    titre: d.titre, description: d.description, quantite: +d.quantite, dateExpiration: toIso(d.dateExpiration), urlImage: d.urlImage || null,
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
              {isAssoc && aDonner && <button className="btn petit" onClick={() => demanderDon(o)}>Demander ce don</button>}
              {!isLoggedIn() && aDonner && <button className="btn alt petit" onClick={login}>Se connecter pour demander</button>}
              {isMerchant && (hasRole('ADMIN') || o.commercantId === username()) && <button className="lien danger" onClick={() => supprimer(o)}>Supprimer</button>}
            </CarteOffre>)
        })}</div>
      </State>
    </>
  )
}
