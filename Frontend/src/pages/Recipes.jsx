import { recipesApi } from '../api'
import { useApi, asList, State, Badge, PageHead } from '../components/ui.jsx'
import { DIFFICULTES } from '../constants.js'

export default function Recipes() {
  const recettes = useApi(recipesApi.list, [])
  const pantry = useApi(recipesApi.pantry, [])
  const favs = useApi(recipesApi.favorites, [])
  const items = asList(recettes.data)
  return (
    <>
      <PageHead title="Recettes anti-gaspillage" />
      <State loading={recettes.loading} error={recettes.error} empty={!items.length}>
        <div className="grid">{items.map((r) => (
          <div className="card" key={r.id}>
            <Badge value={r.difficulte} label={DIFFICULTES[r.difficulte]} /><h3>{r.titre}</h3>
            <p>{r.tempsPreparation} min</p><p>{r.instructions?.slice(0, 140)}…</p>
          </div>))}</div>
      </State>
      <h2>Mon garde-manger</h2>
      <State loading={pantry.loading} error={pantry.error} empty={!asList(pantry.data).length}>
        <div className="grid">{asList(pantry.data).map((p) => <div className="card" key={p.id}><p>{p.nom ?? JSON.stringify(p)}</p></div>)}</div>
      </State>
      <h2>Mes favoris</h2>
      <State loading={favs.loading} error={favs.error} empty={!asList(favs.data).length}>
        <div className="grid">{asList(favs.data).map((f) => <div className="card" key={f.id}><p>{f.titre ?? `Recette ${f.recetteId ?? f.id}`}</p></div>)}</div>
      </State>
    </>
  )
}
