import { eventsApi } from '../api'
import { useApi, asList, run, State, Badge, Form, PageHead, toIso, fmt } from '../components/ui.jsx'
import { TYPES_EVENT } from '../constants.js'
import { hasRole, isLoggedIn, login, username } from '../auth.js'
import { useMyAssociation } from '../hooks.js'

const isActive = (i) => (i.statut ? i.statut === 'INSCRIT' : true)

export default function Events() {
  const { data, loading, error, reload } = useApi(eventsApi.list, [])
  const canManage = hasRole('ASSOCIATION', 'ADMIN')
  const my = useMyAssociation(hasRole('ASSOCIATION'))
  // Les brouillons ne sont montrés qu'aux organisateurs
  const items = asList(data).filter((e) => canManage || e.statut !== 'BROUILLON')
  const me = username()

  return (
    <>
      <PageHead title="Événements solidaires" />
      {canManage && (
        <div className="card"><h3>Créer un événement</h3>
          <Form submit="Créer" onSubmit={(d) => run(eventsApi.create({
            titre: d.titre, type: d.type, lieu: d.lieu, capacite: +d.capacite, description: d.description,
            dateDebut: toIso(d.dateDebut), dateFin: toIso(d.dateFin), organisateurId: me, associationId: my.assocId ?? null,
          }), reload)}
            fields={[
              { name: 'titre', label: 'Titre', required: true }, { name: 'type', label: 'Type', options: TYPES_EVENT, required: true },
              { name: 'lieu', label: 'Lieu', required: true }, { name: 'capacite', label: 'Capacité', type: 'number', min: 1, required: true },
              { name: 'dateDebut', label: 'Début', type: 'datetime-local', required: true }, { name: 'dateFin', label: 'Fin', type: 'datetime-local', required: true },
              { name: 'description', label: 'Description', type: 'textarea' },
            ]} /></div>
      )}
      <State loading={loading} error={error} empty={!items.length}>
        <div className="grid">{items.map((e) => {
          const inscrits = (e.inscriptions || []).filter(isActive)
          const registered = inscrits.some((i) => i.participantId === me)
          return (
            <div className="card" key={e.id}>
              <div className="row"><Badge value={e.statut} /><Badge value="OFF" label={e.type} /></div>
              <h3>{e.titre}</h3><p>{e.lieu} · {fmt(e.dateDebut)}</p>
              <p>Capacité : {e.capacite}{e.inscriptions ? ` · inscrits : ${inscrits.length}` : ''}</p>
              <div className="row">
                {e.statut === 'OUVERT' && !registered && (isLoggedIn()
                  ? <button className="btn" onClick={() => run(eventsApi.register(e.id, me), () => { alert('Inscription enregistrée'); reload() })}>S'inscrire</button>
                  : <button className="btn" onClick={login}>Se connecter pour s'inscrire</button>)}
                {registered && ['OUVERT', 'COMPLET'].includes(e.statut) && (
                  <button className="btn alt" onClick={() => run(eventsApi.unregister(e.id, me), reload)}>Se désinscrire</button>)}
                {canManage && e.statut === 'BROUILLON' && <button className="btn alt" onClick={() => run(eventsApi.action(e.id, 'publish'), reload)}>Publier</button>}
                {canManage && ['OUVERT', 'COMPLET'].includes(e.statut) && <button className="btn alt" onClick={() => run(eventsApi.action(e.id, 'close'), reload)}>Clôturer</button>}
                {canManage && ['OUVERT', 'COMPLET'].includes(e.statut) && <button className="btn alt" onClick={() => run(eventsApi.action(e.id, 'cancel'), reload)}>Annuler</button>}
              </div>
            </div>)
        })}</div>
      </State>
    </>
  )
}
