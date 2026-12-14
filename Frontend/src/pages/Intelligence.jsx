import { useState } from 'react'
import { intelApi } from '../api'
import { Form, PageHead, run } from '../components/ui.jsx'
import { CURRENT_USER } from '../constants.js'

const pct = (x) => (typeof x === 'number' ? `${Math.round(x * 100)} %` : '–')

export default function Intelligence() {
  const [pred, setPred] = useState(null)
  const [recs, setRecs] = useState(null)
  const call = (p, set) => run(p.then((r) => set(r.data)))
  return (
    <>
      <PageHead title="Food Intelligence" />
      <div className="card"><h3>Prédire mes surplus</h3>
        <Form submit="Prédire" onSubmit={(d) => call(intelApi.surplus(d.merchantId || CURRENT_USER.id, d.category), setPred)}
          fields={[{ name: 'merchantId', label: 'Commerçant (id)' }, { name: 'category', label: 'Catégorie (ex : Fruits)', required: true }]} />
        {pred && <p>Quantité attendue : <strong>{pred.expectedQty}</strong> · confiance {pct(pred.confidence)} {pred.reliable ? '(fiable)' : '(peu de données)'}</p>}
      </div>
      <div className="card"><h3>Associations recommandées pour une offre</h3>
        <Form submit="Recommander" onSubmit={(d) => call(intelApi.recommend(d.offerCategory), setRecs)}
          fields={[{ name: 'offerCategory', label: "Catégorie de l'offre (ex : Boulangerie)", required: true }]} />
        {recs && <div className="grid">{(Array.isArray(recs) ? recs : []).map((r, i) => (
          <div className="card" key={r.id ?? i}><h3>Association {r.associationId}</h3><p>Score : {pct(r.score)}</p></div>))}</div>}
      </div>
    </>
  )
}
