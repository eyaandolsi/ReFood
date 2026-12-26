import { useState } from 'react'
import { donationsApi } from '../api'
import { useApi, asList, run, State, Badge, Form, PageHead, toIso, fmt } from '../components/ui.jsx'
import { URGENCES } from '../constants.js'
import { hasRole } from '../auth.js'
import { useMyAssociation } from '../hooks.js'

export default function Donations() {
  const merchant = hasRole('COMMERCANT', 'ADMIN')
  const assocRole = hasRole('ASSOCIATION', 'ADMIN')
  const isAdmin = hasRole('ADMIN')
  const onlyAssoc = hasRole('ASSOCIATION') && !isAdmin
  const my = useMyAssociation(true)
  const [planning, setPlanning] = useState(null)

  // Une association ne voit que ses dons et ses besoins ; commerçant et admin voient tout
  const ready = !onlyAssoc || !!my.assocId
  const params = onlyAssoc ? { associationId: my.assocId } : undefined
  const dons = useApi(() => donationsApi.list(params), [my.assocId, onlyAssoc], ready)
  const needs = useApi(() => donationsApi.needs(params), [my.assocId, onlyAssoc], ready)
  const list = asList(dons.data)
  const assocName = (id) => my.associations.find((a) => a.id === id)?.nom ?? `association ${id}`

  const actionsFor = (d) => {
    const out = []
    if (merchant) {
      if (d.statut === 'DEMANDE') out.push(['accept', 'Accepter'], ['refuse', 'Refuser'])
      if (d.statut === 'ACCEPTE') out.push(['plan', 'Planifier un créneau'])
    }
    if (assocRole && d.statut === 'PLANIFIE') {
      if (!d.creneau?.confirme) out.push(['confirm', 'Confirmer le créneau'])
      out.push(['receive', 'Marquer reçu'])
    }
    if (['DEMANDE', 'ACCEPTE', 'PLANIFIE'].includes(d.statut)) out.push(['cancel', 'Annuler'])
    return out
  }
  const doAction = (d, a) => {
    if (a === 'accept') return run(donationsApi.accept(d.id), dons.reload)
    if (a === 'refuse') {
      const motif = window.prompt('Motif du refus')
      return motif ? run(donationsApi.refuse(d.id, motif), dons.reload) : undefined
    }
    if (a === 'plan') return setPlanning(planning === d.id ? null : d.id)
    if (a === 'confirm') return run(donationsApi.confirmSlot(d.id), dons.reload)
    if (a === 'receive') return run(donationsApi.receive(d.id), dons.reload)
    if (a === 'cancel') return window.confirm('Annuler ce don ?') ? run(donationsApi.cancel(d.id), dons.reload) : undefined
    return undefined
  }

  const needFields = [
    ...(isAdmin ? [{ name: 'associationId', label: 'Association', options: my.associations.map((a) => ({ value: a.id, label: a.nom })), required: true }] : []),
    { name: 'categorie', label: 'Catégorie (ex : Boulangerie)', required: true },
    { name: 'quantite', label: 'Quantité', type: 'number', min: 1, required: true },
    { name: 'urgence', label: 'Urgence', options: URGENCES, required: true },
    { name: 'dateLimite', label: 'Date limite', type: 'date' },
  ]
  const submitNeed = (d) => {
    const associationId = Number(d.associationId || my.assocId)
    if (!associationId) return alert("Choisissez d'abord votre association.")
    run(donationsApi.createNeed({ associationId, categorie: d.categorie, quantite: +d.quantite, urgence: d.urgence, dateLimite: d.dateLimite || null }), needs.reload)
  }

  return (
    <>
      <PageHead title={onlyAssoc ? 'Besoins & dons' : 'Suivi des dons'} />

      {hasRole('ASSOCIATION') && (
        <div className="card">
          <h3>Mon association</h3>
          {my.locked ? <p>Association : <b>{assocName(my.assocId)}</b></p> : (
            <div className="row">
              <select aria-label="Mon association" value={my.assocId || ''} onChange={(e) => my.choose(e.target.value)}>
                <option value="">Choisir mon association…</option>
                {my.associations.map((a) => <option key={a.id} value={a.id}>{a.nom}</option>)}
              </select>
              {!my.assocId && <span className="muted">Choisissez votre association, ou créez-la ci-dessous.</span>}
            </div>)}
          <details><summary>Créer une nouvelle association</summary>
            <Form submit="Créer" onSubmit={(d) => run(donationsApi.createAssociation(d), (r) => { my.reload(); my.choose(String(r.data.id)) })}
              fields={[{ name: 'nom', label: 'Nom', required: true }, { name: 'adresse', label: 'Adresse' }, { name: 'telephone', label: 'Téléphone' }]} />
          </details>
        </div>
      )}

      <h2>Dons</h2>
      {!ready ? <p className="muted">Choisissez votre association pour voir vos dons.</p> : (
        <State loading={dons.loading} error={dons.error} empty={!list.length}>
          <div className="grid">{list.map((d) => (
            <div className="card" key={d.id}>
              <Badge value={d.statut} /><h3>Don n°{d.id} · offre {d.offreId}</h3>
              <p>{assocName(d.associationId)} · quantité : {d.quantite}</p>
              {d.motifRefus && <p>Motif de refus : {d.motifRefus}</p>}
              {d.creneau && <p>Retrait : {fmt(d.creneau.dateDebut)} → {fmt(d.creneau.dateFin)} {d.creneau.confirme ? '(confirmé)' : '(à confirmer)'}</p>}
              <div className="row">{actionsFor(d).map(([a, label]) => (
                <button key={a} className="btn alt" onClick={() => doAction(d, a)}>{label}</button>))}</div>
              {planning === d.id && (
                <Form submit="Planifier" onSubmit={(v) => run(donationsApi.plan(d.id, toIso(v.dateDebut), toIso(v.dateFin)), () => { setPlanning(null); dons.reload() })}
                  fields={[{ name: 'dateDebut', label: 'Début du retrait', type: 'datetime-local', required: true }, { name: 'dateFin', label: 'Fin du retrait', type: 'datetime-local', required: true }]} />)}
            </div>))}</div>
        </State>)}

      <h2>Associations</h2>
      <State loading={false} error={null} empty={!my.associations.length}>
        <div className="grid">{my.associations.map((a) => (
          <div className="card" key={a.id}>
            <h3>{a.nom}</h3><p>{a.adresse} · {a.telephone}</p>
            {a.verifiee ? <Badge value="ACCEPTE" label="Vérifiée" /> : <Badge value="DEMANDE" label="Non vérifiée" />}
            {isAdmin && !a.verifiee && <button className="btn alt" onClick={() => run(donationsApi.verifyAssociation(a.id), my.reload)}>Vérifier</button>}
          </div>))}</div>
      </State>

      <h2>Besoins déclarés</h2>
      {assocRole && <div className="card"><Form submit="Déclarer" onSubmit={submitNeed} fields={needFields} /></div>}
      {ready && (
        <State loading={needs.loading} error={needs.error} empty={!asList(needs.data).length}>
          <div className="grid">{asList(needs.data).map((n) => (
            <div className="card" key={n.id}>
              <Badge value={n.urgence} /><h3>{n.categorie}</h3>
              <p>{assocName(n.associationId)} · quantité : {n.quantite}</p>
              {n.dateLimite && <p>Avant le {new Date(n.dateLimite).toLocaleDateString('fr-FR')}</p>}
            </div>))}</div>
        </State>)}
    </>
  )
}
