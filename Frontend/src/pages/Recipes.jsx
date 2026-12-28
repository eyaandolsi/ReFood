import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, Check, ChefHat, Clock, Heart, ShoppingBasket } from 'lucide-react'
import { recipesApi } from '../api'
import { useApi, asList, run, State, Form, PageHead, Photo, demander, relatif } from '../components/ui.jsx'
import { CarteRecette } from '../components/Cartes.jsx'
import { DIFFICULTES, TYPES_OFFRE } from '../constants.js'
import { hasRole, isLoggedIn, login, username } from '../auth.js'

const finDeJournee = (d) => `${d}T23:59:59`

function GardeManger({ me, pantry, maj }) {
  const items = asList(pantry.data)
  return (
    <section className="panneau">
      <h2>Mon garde-manger</h2>
      <p className="muted">Ajoutez vos produits et leur date : les recettes adaptées remontent en premier.</p>
      <Form submit="Ajouter" onSubmit={(d) => run(recipesApi.addToPantry({ utilisateurId: me, nom: d.nom, datePeremption: d.datePeremption || null }), maj, 'Produit ajouté')}
        fields={[{ name: 'nom', label: 'Produit', required: true, exemple: 'Tomate' }, { name: 'datePeremption', label: 'Date de péremption', type: 'date' }]} />
      <State {...pantry} empty={!items.length} vide="Votre garde-manger est vide.">
        <ul className="produits">{items.map((p) => {
          const jours = p.datePeremption ? (new Date(finDeJournee(p.datePeremption)) - Date.now()) / 86400000 : 99
          return (
            <li key={p.id} className={jours < 0 ? 'perime' : jours <= 3 ? 'bientot' : undefined}><b>{p.nom}</b>
              <span>{!p.datePeremption ? 'sans date' : jours < 0 ? 'périmé' : jours < 1 ? "aujourd'hui" : relatif(finDeJournee(p.datePeremption))}</span>
              <button className="lien danger" aria-label={`Retirer ${p.nom}`} onClick={() => run(recipesApi.removeFromPantry(p.id), maj)}>Retirer</button></li>)
        })}</ul>
      </State>
    </section>)
}

export default function Recipes() {
  const logged = isLoggedIn()
  const me = username()
  const [q, setQ] = useState('')
  const [niveau, setNiveau] = useState('')
  const [temps, setTemps] = useState('')
  const [favSeuls, setFavSeuls] = useState(false)
  const recettes = useApi(recipesApi.list, [])
  const reco = useApi(() => recipesApi.recommended(me), [me], logged)
  const pantry = useApi(() => recipesApi.pantry(me), [me], logged)
  const favs = useApi(() => recipesApi.favorites(me), [me], logged)
  const scores = Object.fromEntries(asList(reco.data).map((x) => [x.recette.id, x.score]))
  const favoris = asList(favs.data).map((f) => f.recette?.id)
  const items = asList(recettes.data).filter((r) => r.titre.toLowerCase().includes(q.toLowerCase())
    && (!niveau || r.difficulte === niveau) && (!temps || r.tempsPreparation <= +temps) && (!favSeuls || favoris.includes(r.id)))
    .sort((a, b) => (scores[b.id] ?? 0) - (scores[a.id] ?? 0))
  const favori = (r) => run(favoris.includes(r.id) ? recipesApi.removeFavorite(me, r.id) : recipesApi.addFavorite(me, r.id), favs.reload)

  return (
    <>
      <PageHead title="Recettes anti-gaspillage" sousTitre={logged ? 'Classées selon ce que vous avez déjà chez vous' : 'Pour cuisiner ce qui reste'} />
      <div className="filtres">
        <input type="search" aria-label="Rechercher une recette" placeholder="Rechercher" value={q} onChange={(e) => setQ(e.target.value)} />
        <select aria-label="Difficulté" value={niveau} onChange={(e) => setNiveau(e.target.value)}><option value="">Toutes les difficultés</option>{Object.entries(DIFFICULTES).map(([k, l]) => <option key={k} value={k}>{l}</option>)}</select>
        <select aria-label="Temps" value={temps} onChange={(e) => setTemps(e.target.value)}><option value="">Toutes les durées</option>{[20, 30, 45].map((t) => <option key={t} value={t}>{t} min maximum</option>)}</select>
        {logged && <label className="case"><input type="checkbox" checked={favSeuls} onChange={(e) => setFavSeuls(e.target.checked)} />Mes favoris ({favoris.length})</label>}
      </div>
      {logged
        ? <GardeManger me={me} pantry={pantry} maj={() => { pantry.reload(); reco.reload() }} />
        : <div className="panneau ligne"><p>Connectez-vous pour suivre votre garde-manger et obtenir la liste de courses de chaque recette.</p><button className="btn petit" onClick={login}>Se connecter</button></div>}
      <State {...recettes} empty={!items.length} vide="Aucune recette ne correspond à votre recherche.">
        <div className="grid">{items.map((r) => (
          <CarteRecette key={r.id} r={r} score={scores[r.id]}>
            {logged && <button className={favoris.includes(r.id) ? 'lien actif' : 'lien'} aria-pressed={favoris.includes(r.id)} onClick={() => favori(r)}><Heart size={16} aria-hidden="true" />{favoris.includes(r.id) ? 'Dans mes favoris' : 'Ajouter aux favoris'}</button>}
          </CarteRecette>))}</div>
      </State>
    </>
  )
}

const quantite = (i) => `${Number(i.quantite).toLocaleString('fr-FR')} ${i.unite ?? ''}`.trim()

export function RecipeDetail() {
  const { id } = useParams()
  const logged = isLoggedIn()
  const api = useApi(() => recipesApi.get(id), [id])
  const courses = useApi(() => recipesApi.courses(id, username()), [id], logged)
  const r = api.data
  const vendre = async () => {
    const d = await demander(`Mettre en vente « ${r.titre} »`, [
      { name: 'quantite', label: 'Nombre de portions', type: 'number', min: 1, valeur: 4, required: true },
      { name: 'typeOffre', label: 'Type', options: Object.entries(TYPES_OFFRE).map(([value, label]) => ({ value, label })), required: true },
    ], "Créer l'offre")
    if (d) run(recipesApi.sell(r.id, { typeOffre: d.typeOffre, quantite: +d.quantite }), api.reload, "L'offre a été créée dans MS01")
  }
  if (!r) return <State {...api} empty={false}><p className="muted">Chargement…</p></State>
  const liste = courses.data
  return (
    <article className="lecture">
      <Link to="/recettes" className="retour"><ArrowLeft size={16} aria-hidden="true" />Toutes les recettes</Link>
      <div className="couverture"><Photo src={r.urlImage} /></div>
      <h1>{r.titre}</h1>
      <p className="infos"><span><Clock size={15} aria-hidden="true" />{r.tempsPreparation} min</span><span><ChefHat size={15} aria-hidden="true" />{DIFFICULTES[r.difficulte]}</span></p>
      <div className="deux">
        <section><h2>Ingrédients</h2><ul className="ingredients">{r.ingredients.map((i) => <li key={i.id}><span>{i.ingredient.nom}</span><span className="muted">{quantite(i)}</span></li>)}</ul></section>
        <section className="panneau"><h2><ShoppingBasket size={20} aria-hidden="true" /> Ma liste de courses</h2>
          {!logged ? <><p className="muted">Connectez-vous pour comparer cette recette avec votre garde-manger.</p><button className="btn petit" onClick={login}>Se connecter</button></> : (
            <State {...courses} empty={!liste} vide="Liste indisponible.">{liste && <>
              <p className="muted">Vous avez déjà {liste.pourcentageDisponible} % des ingrédients.</p>
              {liste.aAcheter.length ? <ul className="ingredients">{liste.aAcheter.map((i) => <li key={i.nom}><label className="case"><input type="checkbox" />{i.nom}</label><span className="muted">{quantite(i)}</span></li>)}</ul> : <p>Il ne manque rien, à vous de jouer.</p>}
              {liste.dejaDisponibles.length > 0 && <p className="petit"><Check size={15} aria-hidden="true" /> Chez vous : {liste.dejaDisponibles.map((i) => (i.aFinir ? `${i.nom} (à finir vite)` : i.nom)).join(', ')}</p>}
            </>}</State>)}
        </section>
      </div>
      <h2>Préparation</h2>
      <ol className="preparation">{r.instructions.split('\n').filter(Boolean).map((e, i) => <li key={i}>{e}</li>)}</ol>
      {hasRole('COMMERCANT', 'ADMIN') && (r.offreId
        ? <p className="muted">Cette recette est déjà en vente (offre n° {r.offreId}).</p>
        : <button className="btn alt" onClick={vendre}>Mettre en vente</button>)}
    </article>
  )
}
