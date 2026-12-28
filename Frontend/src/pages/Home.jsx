import { Link } from 'react-router-dom'
import { offersApi, eventsApi, articlesApi, recipesApi, donationsApi } from '../api'
import { useApi, asList, State, Photo } from '../components/ui.jsx'
import { CarteArticle, CarteEvenement, CarteOffre } from '../components/Cartes.jsx'
import { isLoggedIn, login, mainRole, register } from '../auth.js'

const ETAPES = [
  ['Publier', 'Un commerçant met en ligne ses invendus, avec la quantité et la date limite.'],
  ['Demander', 'Une association vérifiée demande le don, et le stock est réservé.'],
  ['Récupérer', 'Les deux fixent un créneau. Le don reçu entre dans le bilan de l\'association.'],
]

function Section({ titre, lien, texteLien, api, vide, children }) {
  return (
    <section className="sec">
      <div className="titre-sec"><h2>{titre}</h2><Link to={lien}>{texteLien}</Link></div>
      <State {...api} empty={!children.length} vide={vide}><div className="grid">{children}</div></State>
    </section>
  )
}

export default function Home() {
  const offres = useApi(offersApi.list, [])
  const evenements = useApi(() => eventsApi.list({ statut: 'OUVERT' }), [])
  const articles = useApi(() => articlesApi.populaires(3), [])
  const recettes = useApi(recipesApi.list, [])
  const associations = useApi(donationsApi.annuaire, [])

  // Les plus urgentes d'abord
  const dispo = asList(offres.data).filter((o) => o.statutOffre === 'DISPONIBLE')
    .sort((a, b) => (new Date(a.dateExpiration ?? '2999-01-01')) - (new Date(b.dateExpiration ?? '2999-01-01')))
  const prochains = asList(evenements.data).filter((e) => new Date(e.dateDebut) > new Date())
    .sort((a, b) => new Date(a.dateDebut) - new Date(b.dateDebut))

  // Chiffres réels : ils viennent des API de MS01, MS03, MS04 et MS05
  const chiffres = [
    [offres, dispo.reduce((n, o) => n + o.quantite, 0), 'produits à sauver'],
    [associations, asList(associations.data).length, 'associations vérifiées'],
    [evenements, prochains.length, 'événements à venir'],
    [recettes, asList(recettes.data).length, 'recettes anti-gaspillage'],
  ]
  const espace = (mainRole() || 'CITOYEN') === 'CITOYEN' ? '/offres' : '/dashboard'

  return (
    <>
      <section className="hero">
        <Photo src="/images/hero.jpg" />
        <div className="hero-texte">
          <h1>Chaque aliment mérite une seconde chance.</h1>
          <p>ReFood relie les commerçants qui ont des invendus aux associations et aux habitants qui peuvent en profiter.</p>
          <div className="row">
            <Link to="/offres" className="btn">Voir les offres</Link>
            {!isLoggedIn() && <button className="btn clair" onClick={register}>Créer un compte</button>}
          </div>
        </div>
      </section>

      <dl className="chiffres">{chiffres.map(([api, n, libelle]) => (
        <div key={libelle}><dt>{libelle}</dt><dd>{api.loading || api.error ? '–' : n}</dd></div>))}</dl>

      <section className="sec">
        <h2>Du surplus à l'assiette, en trois étapes</h2>
        <ol className="etapes">{ETAPES.map(([titre, texte]) => <li key={titre}><h3>{titre}</h3><p>{texte}</p></li>)}</ol>
      </section>

      <Section titre="À sauver en premier" lien="/offres" texteLien="Toutes les offres" api={offres} vide="Aucune offre disponible aujourd'hui.">
        {dispo.slice(0, 4).map((o) => <CarteOffre key={o.id} o={o} />)}</Section>
      <Section titre="Prochains événements" lien="/evenements" texteLien="Tous les événements" api={evenements} vide="Aucun événement prévu pour l'instant.">
        {prochains.slice(0, 3).map((e) => <CarteEvenement key={e.id} e={e} />)}</Section>
      <Section titre="Les articles les plus aimés" lien="/blog" texteLien="Tout le blog" api={articles} vide="Aucun article publié pour l'instant.">
        {asList(articles.data).map((a) => <CarteArticle key={a.id} a={a} />)}</Section>

      <section className="cta">
        {isLoggedIn()
          ? <><h2>Ravi de vous revoir.</h2><Link to={espace} className="btn">Accéder à mon espace</Link></>
          : <><div><h2>Rejoignez ReFood</h2><p>L'inscription est gratuite. Vous pourrez commenter, vous inscrire aux événements et suivre votre garde-manger.</p></div>
            <div className="row"><button className="btn" onClick={register}>S'inscrire</button><button className="btn clair" onClick={login}>Se connecter</button></div></>}
      </section>
    </>
  )
}
