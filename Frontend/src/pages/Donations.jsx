import { donationsApi } from '../api'
import { useApi, asList, run, State, Badge, Form, PageHead } from '../components/ui.jsx'

// Actions disponibles selon le statut courant (StatutDon)
const ACTIONS = {
  DEMANDE: [['accept', 'Accepter'], ['refuse', 'Refuser'], ['cancel', 'Annuler']],
  ACCEPTE: [['plan', 'Planifier'], ['cancel', 'Annuler']],
  PLANIFIE: [['received', 'Marquer reçu'], ['cancel', 'Annuler']],
}

export default function Donations() {
  const dons = useApi(donationsApi.list, [])
  const assos = useApi(donationsApi.associations, [])
  const needs = useApi(donationsApi.needs, [])
  const list = asList(dons.data)

  return (
    <>
      <PageHead title="Suivi des dons" />
      <State loading={dons.loading} error={dons.error} empty={!list.length}>
        <div className="grid">{list.map((d) => (
          <div className="card" key={d.id}>
            <Badge value={d.statut} /><h3>Don n°{d.id} · offre {d.offreId}</h3><p>Quantité : {d.quantite}</p>
            {d.motifRefus && <p>Motif de refus : {d.motifRefus}</p>}
            <div className="row">{(ACTIONS[d.statut] || []).map(([a, label]) => (
              <button key={a} className="btn alt" onClick={() => run(donationsApi.action(d.id, a), dons.reload)}>{label}</button>))}</div>
          </div>))}</div>
      </State>
      <h2>Associations</h2>
      <State loading={assos.loading} error={assos.error} empty={!asList(assos.data).length}>
        <div className="grid">{asList(assos.data).map((a) => (
          <div className="card" key={a.id}><h3>{a.nom}</h3><p>{a.adresse} · {a.telephone}</p>{a.verifiee && <Badge value="ACCEPTE" label="Vérifiée" />}</div>))}</div>
      </State>
      <h2>Besoins déclarés</h2>
      <div className="card"><Form submit="Déclarer" onSubmit={(d) => run(donationsApi.createNeed(d), needs.reload)}
        fields={[{ name: 'description', label: 'Besoin', required: true }, { name: 'associationId', label: 'Association (id)', type: 'number' }]} /></div>
      <State loading={needs.loading} error={needs.error} empty={!asList(needs.data).length}>
        <div className="grid">{asList(needs.data).map((n) => <div className="card" key={n.id}><p>{n.description ?? JSON.stringify(n)}</p></div>)}</div>
      </State>
    </>
  )
}
