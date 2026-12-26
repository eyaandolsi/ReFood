import { Link } from 'react-router-dom'
import { Recycle, HeartHandshake, BookOpenText } from 'lucide-react'
import { offersApi, eventsApi, articlesApi } from '../api'
import { useApi, asList, State, Badge } from '../components/ui.jsx'
import { isLoggedIn, login, mainRole } from '../auth.js'

// Photos libres (Unsplash). Pour travailler hors-ligne, mettez vos images dans public/images/ et changez les chemins.
const IMG = (id) => `https://images.unsplash.com/${id}?auto=format&fit=crop&w=1200&q=75`
const HERO = IMG('photo-1542838132-92c53300491e')
const THUMBS = [IMG('photo-1488459716781-31db52582fe9'), IMG('photo-1509440159596-0249088772ff'), IMG('photo-1490645935967-10de6ba17061')]
const Photo = ({ src }) => <img src={src} alt="" loading="lazy" onError={(e) => { e.currentTarget.style.display = 'none' }} />

function Latest({ title, to, api, render, filter = () => true }) {
  const { data, loading, error } = useApi(api, [])
  const items = asList(data).filter(filter).slice(0, 3)
  return (
    <section className="sec">
      <div className="row" style={{ justifyContent: 'space-between' }}><h2>{title}</h2><Link to={to}>Tout voir →</Link></div>
      <State loading={loading} error={error} empty={!items.length}><div className="grid">{items.map(render)}</div></State>
    </section>
  )
}

export default function Home() {
  return (
    <>
      <section className="hero">
        <div>
          <span className="pill">Moins de gaspillage, plus de solidarité</span>
          <h1>Chaque aliment mérite une seconde chance.</h1>
          <p>Connectons les surplus des commerçants aux citoyens et aux associations qui en ont besoin.</p>
          <div className="row"><Link to="/offres" className="btn">Découvrir les offres</Link><Link to="/dons" className="btn alt">Je suis une association</Link></div>
        </div>
        <div className="photo"><Photo src={HERO} /><span className="float">🥬 Des surplus aux assiettes</span></div>
      </section>

      <section className="sec">
        <h2>Comment fonctionne ReFood ?</h2>
        <div className="steps">
          <div className="step"><Recycle /><h3>Valoriser</h3><p>Les commerçants publient leurs surplus alimentaires.</p></div>
          <div className="step"><HeartHandshake /><h3>Partager</h3><p>Citoyens et associations réservent offres et dons.</p></div>
          <div className="step"><BookOpenText /><h3>Sensibiliser</h3><p>Recettes, articles et événements pour consommer responsable.</p></div>
        </div>
      </section>

      <Latest title="Dernières offres" to="/offres" api={offersApi.list} render={(o, i) => (
        <div className="card" key={o.id}><div className="thumb"><Photo src={THUMBS[i % 3]} /></div><Badge value={o.statutOffre} /><h3>{o.titre}</h3><p>Quantité : {o.quantite}</p></div>)} />
      <Latest title="Prochains événements" to="/evenements" api={() => eventsApi.list()} filter={(e) => e.statut !== 'BROUILLON'} render={(e) => (
        <div className="card" key={e.id}><Badge value={e.statut} /><h3>{e.titre}</h3><p>{e.lieu}</p></div>)} />
      <Latest title="Derniers articles" to="/blog" api={() => articlesApi.list({ statut: 'PUBLIE' })} render={(a) => (
        <div className="card" key={a.id}><Badge value={a.statut} /><h3>{a.titre}</h3></div>)} />

      <section className="cta"><h2>Prêt à rejoindre le mouvement ?</h2>{isLoggedIn()
        ? <Link to={(mainRole() || 'CITOYEN') === 'CITOYEN' ? '/offres' : '/dashboard'} className="btn">Accéder à mon espace</Link>
        : <button className="btn" onClick={login}>Se connecter ou créer un compte</button>}</section>
    </>
  )
}
