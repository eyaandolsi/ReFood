import { useState } from 'react'
import { offersApi, donationsApi } from '../api'
import { useApi, asList, run, State, Badge, Form, PageHead, toIso, fmt } from '../components/ui.jsx'
import { TYPES_OFFRE } from '../constants.js'
import { hasRole, isLoggedIn, login, username } from '../auth.js'
import { useMyAssociation } from '../hooks.js'

export default function Offers() {
  const { data, loading, error, reload } = useApi(offersApi.list, [])
  const cats = useApi(offersApi.categories, [])
  const isMerchant = hasRole('COMMERCANT', 'ADMIN')
  const isAssoc = hasRole('ASSOCIATION')
  const assoc = useMyAssociation(isAssoc)
  const [q, setQ] = useState('')
  const [type, setType] = useState('')
  const [open, setOpen] = useState(false)
  const [mineOnly, setMineOnly] = useState(false)

  const all = asList(data)
  const hasOwner = all.some((o) => o.commercantId) // disponible quand le backend renvoie commercantId
  const items = all.filter((o) => o.titre?.toLowerCase().includes(q.toLowerCase())
    && (!type || o.typeOffre === type)
    && (!mineOnly || o.commercantId === username()))

  const requestDon = (o) => {
    if (!assoc.assocId) return alert("Choisissez d'abord votre association dans la page « Besoins & dons ».")
    const quantite = Number(window.prompt(`Quantité demandée (disponible : ${o.quantite})`, '1'))
    if (!quantite) return
    run(donationsApi.create({ offreId: o.id, associationId: assoc.assocId, quantite }), () => alert('Demande de don envoyée'))
  }
  const remove = (o) => { if (window.confirm(`Supprimer l'offre « ${o.titre} » ?`)) run(offersApi.remove(o.id), reload) }

  return (
    <>
      <PageHead title="Offres disponibles">
        {isMerchant && <button className="btn" onClick={() => setOpen(!open)}>+ Publier une offre</button>}
      </PageHead>
      {open && isMerchant && (
        <div className="card"><Form submit="Publier" onSubmit={(d) => run(offersApi.create({
          titre: d.titre, description: d.description, quantite: +d.quantite, dateExpiration: toIso(d.dateExpiration),
          typeOffre: d.typeOffre, statutOffre: 'DISPONIBLE', categorieId: d.categorieId ? +d.categorieId : null,
        }), () => { setOpen(false); reload() })}
          fields={[
            { name: 'titre', label: 'Titre', required: true },
            { name: 'description', label: 'Description', type: 'textarea', required: true },
            { name: 'quantite', label: 'Quantité', type: 'number', min: 0, required: true },
            { name: 'dateExpiration', label: "Date d'expiration", type: 'datetime-local', required: true },
            { name: 'typeOffre', label: 'Type', options: Object.keys(TYPES_OFFRE).map((k) => ({ value: k, label: TYPES_OFFRE[k] })), required: true },
            { name: 'categorieId', label: 'Catégorie', options: asList(cats.data).map((c) => ({ value: c.id, label: c.nom })) },
          ]} /></div>
      )}
      <div className="row">
        <input aria-label="Rechercher" placeholder="Rechercher une offre" value={q} onChange={(e) => setQ(e.target.value)} />
        <select aria-label="Type" value={type} onChange={(e) => setType(e.target.value)}>
          <option value="">Gratuite et payante</option>
          {Object.entries(TYPES_OFFRE).map(([k, l]) => <option key={k} value={k}>{l}</option>)}
        </select>
        {isMerchant && hasOwner && <label><input type="checkbox" checked={mineOnly} onChange={(e) => setMineOnly(e.target.checked)} /> Mes offres uniquement</label>}
      </div>
      <State loading={loading} error={error} empty={!items.length}>
        <div className="grid">{items.map((o) => (
          <div className="card" key={o.id}>
            <div className="row"><Badge value={o.statutOffre} /><Badge label={TYPES_OFFRE[o.typeOffre]} value={o.typeOffre} />{o.categorie?.nom && <span className="pill">{o.categorie.nom}</span>}</div>
            <h3>{o.titre}</h3><p>{o.description}</p>
            <p>Quantité : {o.quantite} · expire le {fmt(o.dateExpiration)}</p>
            <div className="row">
              {isAssoc && o.typeOffre === 'OFFRE_GRATUITE' && o.statutOffre === 'DISPONIBLE' && (
                <button className="btn alt" onClick={() => requestDon(o)}>Demander ce don</button>)}
              {!isLoggedIn() && o.typeOffre === 'OFFRE_GRATUITE' && o.statutOffre === 'DISPONIBLE' && (
                <button className="btn alt" onClick={login}>Se connecter pour demander</button>)}
              {isMerchant && <button className="btn alt" onClick={() => remove(o)}>Supprimer</button>}
            </div>
          </div>))}</div>
      </State>
    </>
  )
}
