import { useState } from 'react'
import { donationsApi, offersApi } from '../api'
import { useApi, asList, run, State, Badge, Form, PageHead, Photo, toIso, fmt, fmtJour, confirmer, demander, toast } from '../components/ui.jsx'
import { URGENCES } from '../constants.js'
import { hasRole } from '../auth.js'
import { useMyAssociation } from '../hooks.js'

export default function Donations() {
  const merchant = hasRole('COMMERCANT', 'ADMIN')
  const assocRole = hasRole('ASSOCIATION', 'ADMIN')
  const isAdmin = hasRole('ADMIN')
  const onlyAssoc = hasRole('ASSOCIATION') && !isAdmin
  const my = useMyAssociation(true)

  // Une association ne voit que ses dons et ses besoins ; commerçant et admin voient tout
  const ready = !onlyAssoc || !!my.assocId
  const params = onlyAssoc ? { associationId: my.assocId } : undefined
  const dons = useApi(() => donationsApi.list(params), [my.assocId, onlyAssoc], ready)
  const needs = useApi(() => donationsApi.needs(params), [my.assocId, onlyAssoc], ready)
  const offres = asList(useApi(offersApi.list, []).data)
  const offre = (id) => offres.find((o) => o.id === id)
  const [statut, setStatut] = useState('')
  // Les demandes à traiter d'abord, puis les plus récentes
  const list = asList(dons.data).filter((d) => !statut || d.statut === statut)
    .sort((a, b) => (b.statut === 'DEMANDE') - (a.statut === 'DEMANDE') || new Date(b.dateDemande) - new Date(a.dateDemande))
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
  const doAction = async (d, a) => {
    if (a === 'accept') return run(donationsApi.accept(d.id), dons.reload, 'Don accepté, le stock est réservé')
    if (a === 'refuse') {
      const v = await demander('Refuser ce don', [{ name: 'motif', label: 'Motif du refus', type: 'textarea', max: 255, required: true }], 'Refuser')
      return v && run(donationsApi.refuse(d.id, v.motif), dons.reload, 'Don refusé')
    }
    if (a === 'plan') {
      const v = await demander('Planifier le retrait', [{ name: 'dateDebut', label: 'Début', type: 'datetime-local', required: true }, { name: 'dateFin', label: 'Fin', type: 'datetime-local', required: true }], 'Planifier')
      return v && run(donationsApi.plan(d.id, toIso(v.dateDebut), toIso(v.dateFin)), dons.reload, 'Créneau proposé')
    }
    if (a === 'confirm') return run(donationsApi.confirmSlot(d.id), dons.reload, 'Créneau confirmé')
    if (a === 'receive') return run(donationsApi.receive(d.id), dons.reload, 'Don marqué comme reçu')
    return await confirmer('Annuler ce don ?', 'Annuler le don') && run(donationsApi.cancel(d.id), dons.reload, 'Don annulé')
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
    if (!associationId) return toast("Choisissez d'abord votre association.", 'erreur')
    run(donationsApi.createNeed({ associationId, categorie: d.categorie, quantite: +d.quantite, urgence: d.urgence, dateLimite: d.dateLimite || null }), needs.reload, 'Besoin déclaré')
  }

  const BOUTONS = { accept: 'btn petit', plan: 'btn petit', confirm: 'btn petit', receive: 'btn petit' } // les autres sont de simples liens

  return (
    <>
      <PageHead title={onlyAssoc ? 'Besoins et dons' : 'Suivi des dons'} sousTitre={onlyAssoc ? 'Demandez un don depuis les offres gratuites, puis suivez-le ici' : 'Acceptez les demandes et fixez les créneaux de retrait'} />

      {hasRole('ASSOCIATION') && (
        <section className="panneau">
          <h2>Mon association</h2>
          {my.locked ? <p>{my.assoc.nom} <Badge value={my.assoc.verifiee ? 'ACCEPTE' : 'DEMANDE'} label={my.assoc.verifiee ? 'Vérifiée' : 'En attente de vérification'} /></p> : (
            <select aria-label="Mon association" value={my.assocId || ''} onChange={(e) => my.choose(e.target.value)}>
              <option value="">Choisir mon association…</option>
              {my.choix.map((a) => <option key={a.id} value={a.id}>{a.nom}</option>)}
            </select>)}
          <details><summary>Créer une autre association</summary>
            <Form submit="Créer" onSubmit={(d) => run(donationsApi.createAssociation(d), (r) => { my.reload(); my.choose(String(r.data.id)) }, "Association créée. L'administrateur doit la vérifier avant votre première demande.")}
              fields={[{ name: 'nom', label: 'Nom', required: true }, { name: 'adresse', label: 'Adresse' }, { name: 'telephone', label: 'Téléphone' }]} />
          </details>
        </section>
      )}

      <div className="titre-sec"><h2>Dons</h2>
        <select aria-label="Filtrer par statut" value={statut} onChange={(e) => setStatut(e.target.value)}><option value="">Tous les statuts</option>
          {[['DEMANDE', 'À traiter'], ['ACCEPTE', 'Acceptés'], ['PLANIFIE', 'Planifiés'], ['RECU', 'Reçus'], ['REFUSE', 'Refusés'], ['ANNULE', 'Annulés']].map(([v, l]) => <option key={v} value={v}>{l}</option>)}</select></div>
      {!ready ? <p className="muted">Choisissez votre association pour voir vos dons.</p> : (
        <State {...dons} empty={!list.length} vide="Aucun don dans cette liste.">
          <ul className="dons">{list.map((d) => (
            <li key={d.id}>
              <div className="vignette"><Photo src={offre(d.offreId)?.urlImage} /></div>
              <div className="don-texte"><h3>{offre(d.offreId)?.titre ?? `Offre n° ${d.offreId}`}</h3>
                <p>{d.quantite} unités pour {assocName(d.associationId)}, demandées le {fmtJour(d.dateDemande)}</p>
                {d.motifRefus && <p>Motif du refus : {d.motifRefus}</p>}
                {d.creneau && <p>Retrait {fmt(d.creneau.dateDebut)} {d.creneau.confirme ? '(confirmé)' : '(à confirmer)'}</p>}</div>
              <Badge value={d.statut} />
              <div className="row">{actionsFor(d).map(([a, label]) => <button key={a} className={BOUTONS[a] ?? 'lien danger'} onClick={() => doAction(d, a)}>{label}</button>)}</div>
            </li>))}</ul>
        </State>)}

      <h2>Besoins déclarés</h2>
      {assocRole && <details className="panneau"><summary>Déclarer un besoin</summary><Form submit="Déclarer" onSubmit={submitNeed} fields={needFields} /></details>}
      {ready && (
        <State {...needs} empty={!asList(needs.data).length} vide="Aucun besoin déclaré.">
          <div className="defile"><table><thead><tr><th>Produits</th><th>Quantité</th><th>Association</th><th>Avant le</th><th>Urgence</th></tr></thead><tbody>
            {asList(needs.data).map((n) => <tr key={n.id}><td>{n.categorie}</td><td>{n.quantite}</td><td>{assocName(n.associationId)}</td><td>{fmtJour(n.dateLimite) || '–'}</td><td><Badge value={n.urgence} /></td></tr>)}
          </tbody></table></div>
        </State>)}

      {!onlyAssoc && <>
        <h2>Associations</h2>
        <State empty={!my.associations.length} vide="Aucune association inscrite.">
          <div className="grid">{my.associations.map((a) => (
            <article className="card" key={a.id}><div className="thumb"><Photo src={a.urlImage} /></div>
              <h3>{a.nom}</h3><p>{a.adresse}</p>
              <div className="row actions"><Badge value={a.verifiee ? 'ACCEPTE' : 'DEMANDE'} label={a.verifiee ? 'Vérifiée' : 'Non vérifiée'} />
                {isAdmin && !a.verifiee && <button className="btn petit" onClick={() => run(donationsApi.verifyAssociation(a.id), my.reload, `${a.nom} est vérifiée`)}>Vérifier</button>}</div>
            </article>))}</div>
        </State></>}
    </>
  )
}
