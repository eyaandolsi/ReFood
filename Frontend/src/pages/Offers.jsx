import { useState } from 'react'
import { offersApi, donationsApi } from '../api'
import { useApi, asList, run, State, Badge, Form, PageHead } from '../components/ui.jsx'
import { TYPES_OFFRE } from '../constants.js'

export default function Offers() {
  const { data, loading, error, reload } = useApi(offersApi.list, [])
  const [q, setQ] = useState('')
  const [type, setType] = useState('')
  const [open, setOpen] = useState(false)
  const items = asList(data).filter((o) => o.titre?.toLowerCase().includes(q.toLowerCase()) && (!type || o.typeOffre === type))

  return (
    <>
      <PageHead title="Offres disponibles"><button className="btn" onClick={() => setOpen(!open)}>+ Publier une offre</button></PageHead>
      {open && (
        <div className="card"><Form submit="Publier" onSubmit={(d) => run(offersApi.create({ ...d, quantite: +d.quantite }), () => { setOpen(false); reload() })}
          fields={[
            { name: 'titre', label: 'Titre', required: true }, { name: 'quantite', label: 'Quantité', type: 'number', required: true },
            { name: 'dateExpiration', label: "Date d'expiration", type: 'datetime-local', required: true },
            { name: 'typeOffre', label: 'Type', options: Object.keys(TYPES_OFFRE), required: true },
            { name: 'description', label: 'Description', type: 'textarea' },
          ]} /></div>
      )}
      <div className="row">
        <input aria-label="Rechercher" placeholder="Rechercher une offre" value={q} onChange={(e) => setQ(e.target.value)} />
        <select aria-label="Type" value={type} onChange={(e) => setType(e.target.value)}>
          <option value="">Gratuite et payante</option>
          {Object.entries(TYPES_OFFRE).map(([k, l]) => <option key={k} value={k}>{l}</option>)}
        </select>
      </div>
      <State loading={loading} error={error} empty={!items.length}>
        <div className="grid">{items.map((o) => (
          <div className="card" key={o.id}>
            <div className="row"><Badge value={o.statutOffre} /><Badge label={TYPES_OFFRE[o.typeOffre]} value={o.typeOffre} /></div>
            <h3>{o.titre}</h3><p>{o.description}</p>
            <p>Quantité : {o.quantite} · expire le {o.dateExpiration && new Date(o.dateExpiration).toLocaleString('fr-FR')}</p>
            {o.typeOffre === 'OFFRE_GRATUITE' && o.statutOffre === 'DISPONIBLE' && (
              <button className="btn alt" onClick={() => run(donationsApi.create({ offreId: o.id, quantite: 1 }), () => alert('Demande de don envoyée'))}>Demander ce don</button>)}
          </div>))}</div>
      </State>
    </>
  )
}
