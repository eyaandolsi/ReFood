import { useState } from 'react'
import { intelApi, donationsApi } from '../api'
import { useApi, asList, Form, PageHead, run, State } from '../components/ui.jsx'
import { hasRole, username } from '../auth.js'
import { useMyAssociation } from '../hooks.js'

const pct = (x) => (typeof x === 'number' ? `${Math.round(x * 100)} %` : '–')

export default function Intelligence() {
  const isAdmin = hasRole('ADMIN')
  const isMerchant = hasRole('COMMERCANT', 'ADMIN')
  const isAssoc = hasRole('ASSOCIATION')
  const my = useMyAssociation(isAssoc)
  const assocs = useApi(donationsApi.associations, [])
  const nameOf = (id) => asList(assocs.data).find((a) => String(a.id) === String(id))?.nom ?? `Association ${id}`
  const [pred, setPred] = useState(null)
  const [recs, setRecs] = useState(null)
  const [reliable, setReliable] = useState(null)
  const mine = useApi(() => intelApi.byAssociation(my.assocId), [my.assocId], isAssoc && !!my.assocId)
  const all = useApi(intelApi.all, [], isAdmin)
  const call = (p, set) => run(p.then((r) => set(r.data)))

  return (
    <>
      <PageHead title="Food Intelligence" />
      {isMerchant && (
        <>
          <div className="card"><h3>Prédire mes surplus</h3>
            <Form submit="Prédire" onSubmit={(d) => call(intelApi.surplus(isAdmin && d.merchantId ? d.merchantId : username(), d.category), setPred)}
              fields={[...(isAdmin ? [{ name: 'merchantId', label: 'Commerçant (identifiant, vide = moi)' }] : []), { name: 'category', label: 'Catégorie (ex : Fruits)', required: true }]} />
            {pred && <p>Quantité attendue : <strong>{pred.expectedQty}</strong> · confiance {pct(pred.confidence)} {pred.forDate && `· pour le ${new Date(pred.forDate).toLocaleDateString('fr-FR')}`}</p>}
            <button className="btn alt" onClick={() => call(intelApi.reliable(), setReliable)}>Voir les prédictions fiables</button>
            {reliable && <div className="grid">{(Array.isArray(reliable) ? reliable : [])
              .filter((r) => isAdmin || r.merchantId === username())
              .map((r) => <div className="card" key={r.id}><h3>{r.category}</h3><p>{r.expectedQty} · confiance {pct(r.confidence)}</p></div>)}</div>}
          </div>
          <div className="card"><h3>Associations recommandées pour une offre</h3>
            <Form submit="Recommander" onSubmit={(d) => call(intelApi.recommend(d.offerCategory), setRecs)}
              fields={[{ name: 'offerCategory', label: "Catégorie de l'offre (ex : Boulangerie)", required: true }]} />
            {recs && <div className="grid">{(Array.isArray(recs) ? recs : []).map((r, i) => (
              <div className="card" key={r.id ?? i}><h3>{nameOf(r.associationId)}</h3><p>Score : {pct(r.score)}</p></div>))}</div>}
          </div>
        </>
      )}
      {isAssoc && (
        <div className="card"><h3>Offres recommandées pour mon association</h3>
          {!my.assocId ? <p className="muted">Choisissez votre association dans « Besoins &amp; dons ».</p> : (
            <State loading={mine.loading} error={mine.error} empty={!asList(mine.data).length}>
              <div className="grid">{asList(mine.data).map((r, i) => <div className="card" key={r.id ?? i}><h3>{r.offerCategory}</h3><p>Score : {pct(r.score)}</p></div>)}</div>
            </State>)}
        </div>
      )}
      {isAdmin && (
        <div className="card"><h3>Administration de l'analyse</h3>
          <button className="btn" onClick={() => run(intelApi.refresh(), () => { alert('Analyse relancée'); all.reload() })}>Relancer l'analyse</button>
          <h3>Toutes les recommandations</h3>
          <State loading={all.loading} error={all.error} empty={!asList(all.data).length}>
            <div className="grid">{asList(all.data).map((r, i) => <div className="card" key={r.id ?? i}><h3>{nameOf(r.associationId)}</h3><p>{r.offerCategory} · {pct(r.score)}</p></div>)}</div>
          </State>
        </div>
      )}
      <p className="note">Les prédictions sont des estimations, pas des certitudes.</p>
    </>
  )
}
