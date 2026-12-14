import { eventsApi } from '../api'
import { useApi, asList, run, State, Badge, Form, PageHead } from '../components/ui.jsx'
import { CURRENT_USER, TYPES_EVENT } from '../constants.js'

export default function Events() {
  const { data, loading, error, reload } = useApi(eventsApi.list, [])
  const items = asList(data)
  const fmt = (d) => d && new Date(d).toLocaleString('fr-FR')
  return (
    <>
      <PageHead title="Événements solidaires" />
      <div className="card"><h3>Créer un événement</h3>
        <Form submit="Créer" onSubmit={(d) => run(eventsApi.create({ ...d, capacite: +d.capacite, organisateurId: CURRENT_USER.id }), reload)}
          fields={[
            { name: 'titre', label: 'Titre', required: true }, { name: 'type', label: 'Type', options: TYPES_EVENT, required: true },
            { name: 'lieu', label: 'Lieu', required: true }, { name: 'capacite', label: 'Capacité', type: 'number', required: true },
            { name: 'dateDebut', label: 'Début', type: 'datetime-local', required: true }, { name: 'dateFin', label: 'Fin', type: 'datetime-local', required: true },
            { name: 'description', label: 'Description', type: 'textarea' },
          ]} /></div>
      <State loading={loading} error={error} empty={!items.length}>
        <div className="grid">{items.map((e) => (
          <div className="card" key={e.id}>
            <div className="row"><Badge value={e.statut} /><Badge value="OFF" label={e.type} /></div>
            <h3>{e.titre}</h3><p>{e.lieu} · {fmt(e.dateDebut)}</p><p>Capacité : {e.capacite}</p>
            <div className="row">
              {e.statut === 'BROUILLON' && <button className="btn alt" onClick={() => run(eventsApi.action(e.id, 'publish'), reload)}>Publier</button>}
              {e.statut === 'OUVERT' && <button className="btn" onClick={() => run(eventsApi.register(e.id, CURRENT_USER.id), () => { alert('Inscription enregistrée'); reload() })}>S'inscrire</button>}
              {['OUVERT', 'COMPLET'].includes(e.statut) && <button className="btn alt" onClick={() => run(eventsApi.action(e.id, 'cancel'), reload)}>Annuler</button>}
            </div>
          </div>))}</div>
      </State>
    </>
  )
}
