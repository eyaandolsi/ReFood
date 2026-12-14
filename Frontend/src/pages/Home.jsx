import { Link } from 'react-router-dom'
import { offersApi, eventsApi, articlesApi } from '../api'
import { useApi, asList, State, Badge } from '../components/ui.jsx'

function Latest({ title, to, api, render }) {
  const { data, loading, error } = useApi(api, [])
  const items = asList(data).slice(0, 3)
  return (
    <section style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
      <div className="row" style={{ justifyContent: 'space-between' }}><h2 style={{ fontSize: 26 }}>{title}</h2><Link to={to}>Tout voir</Link></div>
      <State loading={loading} error={error} empty={!items.length}><div className="grid">{items.map(render)}</div></State>
    </section>
  )
}

export default function Home() {
  return (
    <>
      <section className="hero">
        <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
          <h1>Moins de gaspillage, plus de solidarité.</h1>
          <p>Une application, trois solutions : valoriser les surplus, mobiliser autour d'événements solidaires, sensibiliser par le blog et les recettes.</p>
          <div className="row"><Link to="/offres" className="btn">Voir les offres</Link><Link to="/dons" className="btn alt">Je suis une association</Link></div>
        </div>
        <div className="card ai"><h3>L'IA en plus</h3><p>Elle prévoit les surplus, recommande des offres et suggère des recettes.</p></div>
      </section>
      <div className="grid">
        <div className="card"><h3>Valoriser</h3><p>Offres à prix réduit et surplus gratuits donnés aux associations.</p></div>
        <div className="card"><h3>Mobiliser</h3><p>Collectes, ateliers anti-gaspillage et distributions de repas.</p></div>
        <div className="card"><h3>Sensibiliser</h3><p>Articles sur l'anti-gaspillage et recettes pour cuisiner les restes.</p></div>
      </div>
      <Latest title="Dernières offres" to="/offres" api={offersApi.list} render={(o) => (
        <div className="card" key={o.id}><Badge value={o.statutOffre} /><h3>{o.titre}</h3><p>Quantité : {o.quantite}</p></div>)} />
      <Latest title="Prochains événements" to="/evenements" api={eventsApi.list} render={(e) => (
        <div className="card" key={e.id}><Badge value={e.statut} /><h3>{e.titre}</h3><p>{e.lieu}</p></div>)} />
      <Latest title="Derniers articles" to="/blog" api={articlesApi.list} render={(a) => (
        <div className="card" key={a.id}><Badge value={a.statut} /><h3>{a.titre}</h3></div>)} />
    </>
  )
}
