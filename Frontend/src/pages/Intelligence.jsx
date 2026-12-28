import { useState } from 'react'
import { TriangleAlert } from 'lucide-react'
import { intelApi, donationsApi, offersApi } from '../api'
import { useApi, asList, PageHead, run, State, Badge } from '../components/ui.jsx'
import { hasRole, username } from '../auth.js'
import { useMyAssociation } from '../hooks.js'

const pct = (x) => (typeof x === 'number' ? `${Math.round(x * 100)} %` : '–')

export default function Intelligence() {
  const isAdmin = hasRole('ADMIN')
  const isMerchant = hasRole('COMMERCANT', 'ADMIN')
  const isAssoc = hasRole('ASSOCIATION')
  const my = useMyAssociation(isAssoc)
  const assocs = useApi(donationsApi.associations, [])
  const categories = asList(useApi(offersApi.categories, [], isMerchant).data).map((c) => c.nom)
  const nameOf = (id) => asList(assocs.data).find((a) => String(a.id) === String(id))?.nom ?? `Association ${id}`
  const [commercant, setCommercant] = useState(isAdmin ? 'commercant1' : username())
  const [pred, setPred] = useState(null)
  const [recs, setRecs] = useState(null)
  const mine = useApi(() => intelApi.byAssociation(my.assocId), [my.assocId], isAssoc && !!my.assocId)
  const all = useApi(intelApi.all, [], isAdmin)

  // Un choix de catégorie donne la prédiction et les associations à contacter
  const predire = (category) => {
    setPred(null); setRecs(null)
    if (!category) return
    run(intelApi.surplus(commercant, category), (r) => setPred(r.data))
    run(intelApi.recommend(category), (r) => setRecs(asList(r.data)))
  }

  return (
    <>
      <PageHead title="Food Intelligence" sousTitre="Anticiper les surplus et trouver la bonne association" />
      {isMerchant && (
        <section className="panneau"><h2>Quel surplus prévoir ?</h2>
          <div className="filtres">
            {isAdmin && <input aria-label="Identifiant du commerçant" value={commercant} onChange={(e) => setCommercant(e.target.value)} />}
            <select aria-label="Catégorie" defaultValue="" onChange={(e) => predire(e.target.value)}><option value="">Choisir une catégorie…</option>{categories.map((c) => <option key={c}>{c}</option>)}</select>
          </div>
          {pred && (
            <div className={pred.alerte ? 'prediction alerte' : 'prediction'} aria-live="polite">
              <p className="grand-nombre"><b>{pred.expectedQty}</b> unités attendues la semaine prochaine</p>
              {pred.alerte && <p className="chaud"><TriangleAlert size={18} aria-hidden="true" /> Surplus élevé : prévenez les associations dès maintenant.</p>}
              <p>{pred.explication}</p>
              <label className="confiance">Confiance : {pct(pred.confidence)}<meter min="0" max="1" low="0.6" high="0.8" optimum="1" value={pred.confidence} /></label>
            </div>)}
          {recs && <><h3>Associations à contacter</h3>
            <ul className="ingredients">{recs.map((r, i) => <li key={r.id ?? i}><span>{nameOf(r.associationId)}</span><span className="muted">compatibilité {pct(r.score)}</span></li>)}</ul></>}
        </section>
      )}
      {isAssoc && (
        <section className="panneau"><h2>Catégories recommandées pour mon association</h2>
          {!my.assocId ? <p className="muted">Choisissez votre association dans « Besoins et dons ».</p> : (
            <State {...mine} empty={!asList(mine.data).length} vide="Pas encore de recommandation pour votre association. Elles apparaissent quand un commerçant analyse une catégorie.">
              <ul className="ingredients">{asList(mine.data).map((r, i) => <li key={r.id ?? i}><span>{r.offerCategory}</span><span className="muted">compatibilité {pct(r.score)}</span></li>)}</ul>
            </State>)}
        </section>
      )}
      {isAdmin && (
        <section className="panneau"><div className="titre-sec"><h2>Toutes les recommandations</h2>
          <button className="btn petit" onClick={() => run(intelApi.refresh(), all.reload, 'Analyse relancée')}>Relancer l'analyse</button></div>
          <State {...all} empty={!asList(all.data).length} vide="Aucune recommandation enregistrée.">
            <div className="defile"><table><thead><tr><th>Association</th><th>Catégorie</th><th>Compatibilité</th></tr></thead><tbody>{asList(all.data).slice(0, 12).map((r, i) => <tr key={r.id ?? i}><td>{nameOf(r.associationId)}</td><td>{r.offerCategory}</td><td><Badge label={pct(r.score)} value="x" /></td></tr>)}</tbody></table></div>
          </State>
        </section>
      )}
      <p className="note">Les prédictions sont des estimations, pas des certitudes. Elles prolongent la tendance des 8 dernières semaines.</p>
    </>
  )
}
