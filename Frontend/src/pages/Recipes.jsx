import { useState } from 'react'
import { recipesApi } from '../api'
import { useApi, asList, run, State, Badge, Form, PageHead } from '../components/ui.jsx'
import { DIFFICULTES } from '../constants.js'
import { hasRole, isLoggedIn, login, username } from '../auth.js'

export default function Recipes() {
  const logged = isLoggedIn()
  const me = username()
  const canSell = hasRole('COMMERCANT', 'ADMIN')
  const [q, setQ] = useState('')
  const recettes = useApi(recipesApi.list, [])
  const reco = useApi(() => recipesApi.recommended(me), [me], logged)
  const pantry = useApi(() => recipesApi.pantry(me), [me], logged)
  const favs = useApi(() => recipesApi.favorites(me), [me], logged)
  const items = asList(recettes.data).filter((r) => r.titre?.toLowerCase().includes(q.toLowerCase()))

  const sell = (r) => {
    const quantite = Number(window.prompt('Quantité à mettre en vente', '1'))
    if (!quantite) return
    const gratuite = window.confirm('OK = offre gratuite, Annuler = offre payante')
    run(recipesApi.sell(r.id, { typeOffre: gratuite ? 'OFFRE_GRATUITE' : 'OFFRE_PAYANTE', quantite }), () => alert('Offre créée à partir de la recette'))
  }

  return (
    <>
      <PageHead title="Recettes anti-gaspillage" />
      <div className="row"><input aria-label="Rechercher" placeholder="Rechercher une recette" value={q} onChange={(e) => setQ(e.target.value)} /></div>
      <State loading={recettes.loading} error={recettes.error} empty={!items.length}>
        <div className="grid">{items.map((r) => (
          <div className="card" key={r.id}>
            {r.urlImage && <div className="thumb"><img src={r.urlImage} alt="" loading="lazy" onError={(e) => { e.currentTarget.style.display = 'none' }} /></div>}
            <Badge value={r.difficulte} label={DIFFICULTES[r.difficulte]} /><h3>{r.titre}</h3>
            <p>{r.tempsPreparation} min</p><p>{r.instructions?.slice(0, 140)}…</p>
            <div className="row">
              {logged && <button className="btn alt" onClick={() => run(recipesApi.addFavorite(me, r.id), favs.reload)}>♥ Favori</button>}
              {canSell && <button className="btn alt" onClick={() => sell(r)}>Vendre en offre</button>}
            </div>
          </div>))}</div>
      </State>

      {!logged ? (
        <div className="card"><p>Connectez-vous pour gérer vos favoris, votre garde-manger et recevoir des recommandations.</p><button className="btn" onClick={login}>Se connecter</button></div>
      ) : (
        <>
          <h2>Recommandées pour moi</h2>
          <State loading={reco.loading} error={reco.error} empty={!asList(reco.data).length}>
            <div className="grid">{asList(reco.data).map((x) => <div className="card" key={x.recette?.id}><h3>{x.recette?.titre}</h3><p>Score : {x.score}</p></div>)}</div>
          </State>

          <h2>Mon garde-manger</h2>
          <div className="card"><Form submit="Ajouter" onSubmit={(d) => run(recipesApi.addToPantry({ utilisateurId: me, nom: d.nom, datePeremption: d.datePeremption || null }), pantry.reload)}
            fields={[{ name: 'nom', label: 'Produit', required: true }, { name: 'datePeremption', label: 'Date de péremption', type: 'date' }]} /></div>
          <State loading={pantry.loading} error={pantry.error} empty={!asList(pantry.data).length}>
            <div className="grid">{asList(pantry.data).map((p) => (
              <div className="card" key={p.id}><p><b>{p.nom}</b>{p.datePeremption && ` · périme le ${new Date(p.datePeremption).toLocaleDateString('fr-FR')}`}</p>
                <button className="btn alt" onClick={() => run(recipesApi.removeFromPantry(p.id), pantry.reload)}>Retirer</button></div>))}</div>
          </State>

          <h2>Mes favoris</h2>
          <State loading={favs.loading} error={favs.error} empty={!asList(favs.data).length}>
            <div className="grid">{asList(favs.data).map((f) => (
              <div className="card" key={f.id}><p>{f.recette?.titre ?? `Recette ${f.id}`}{f.note ? ` · ${f.note}/5` : ''}</p>
                {f.recette?.id && <button className="btn alt" onClick={() => run(recipesApi.removeFavorite(me, f.recette.id), favs.reload)}>Retirer</button>}</div>))}</div>
          </State>
        </>
      )}
    </>
  )
}
