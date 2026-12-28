import { Link } from 'react-router-dom'
import { BarChart, Bar, CartesianGrid, Legend, XAxis, YAxis, Tooltip, ResponsiveContainer } from 'recharts'
import { TriangleAlert } from 'lucide-react'
import { offersApi, donationsApi, eventsApi, articlesApi, intelApi } from '../api'
import { useApi, asList, Badge, PageHead, State, fmt, relatif, run } from '../components/ui.jsx'
import { hasRole, profile, username } from '../auth.js'
import { useMyAssociation } from '../hooks.js'

const COULEURS = ['#245C45', '#F29A62', '#A8C96A', '#7A5C99', '#4F8FA8']
const compter = (l, cle, ...valeurs) => l.filter((x) => valeurs.includes(x[cle])).length

const Kpis = ({ valeurs }) => <dl className="kpis">{valeurs.map(([libelle, n, alerte]) => <div key={libelle} className={alerte ? 'kpi alerte' : 'kpi'}><dt>{libelle}</dt><dd>{n}</dd></div>)}</dl>

function TableauDons({ dons, offres, vide }) {
  const titre = (id) => offres.find((o) => o.id === id)?.titre ?? `Offre n° ${id}`
  if (!dons.length) return <p className="muted">{vide}</p>
  return (
    <div className="defile"><table><thead><tr><th>Produit</th><th>Quantité</th><th>Demandé</th><th>Statut</th></tr></thead><tbody>
      {dons.slice(0, 6).map((d) => <tr key={d.id}><td>{titre(d.offreId)}</td><td>{d.quantite}</td><td>{relatif(d.dateDemande)}</td><td><Badge value={d.statut} /></td></tr>)}
    </tbody></table></div>)
}
const plusRecents = (dons) => [...dons].sort((a, b) => new Date(b.dateDemande) - new Date(a.dateDemande))

function TableauCommercant() {
  const me = username()
  const offresApi = useApi(offersApi.list, [])
  const offres = asList(offresApi.data)
  const miennes = offres.filter((o) => o.commercantId === me)
  const mesIds = miennes.map((o) => o.id)
  const dons = asList(useApi(() => donationsApi.list(), []).data).filter((d) => mesIds.includes(d.offreId))
  const histo = useApi(() => intelApi.historique(me), [me])
  const alertes = asList(useApi(() => intelApi.alertes(me), [me]).data)

  // Une ligne par semaine, une colonne par catégorie. Seules les 4 plus grandes catégories sont tracées.
  const lignes = asList(histo.data)
  const totaux = lignes.reduce((t, l) => ({ ...t, [l.categorie]: (t[l.categorie] ?? 0) + l.quantite }), {})
  const categories = Object.keys(totaux).sort((a, b) => totaux[b] - totaux[a]).slice(0, 4)
  const semaines = [...new Set(lignes.map((l) => l.semaine))].sort().map((s) => ({
    s: new Date(s).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short' }),
    ...Object.fromEntries(lignes.filter((l) => l.semaine === s).map((l) => [l.categorie, l.quantite])),
  }))
  return (
    <>
      <Kpis valeurs={[
        ['Offres en ligne', compter(miennes, 'statutOffre', 'DISPONIBLE')],
        ['À sauver sous 48 h', miennes.filter((o) => o.aSauverVite).length, miennes.some((o) => o.aSauverVite)],
        ['Demandes à traiter', compter(dons, 'statut', 'DEMANDE'), compter(dons, 'statut', 'DEMANDE') > 0],
        ['Unités données', dons.filter((d) => d.statut === 'RECU').reduce((n, d) => n + d.quantite, 0)],
      ]} />
      {alertes.map((a) => (
        <div className="alerte-surplus" key={a.category}><TriangleAlert size={20} aria-hidden="true" />
          <div><b>Surplus élevé prévu en « {a.category} »</b><p>{a.explication}</p></div><Link className="btn petit" to="/intelligence">Voir</Link></div>))}
      <section className="panneau"><h2>Quantités proposées par semaine</h2>
        <State {...histo} empty={!semaines.length} vide="Publiez des offres pour voir votre historique.">
          <ResponsiveContainer width="100%" height={280}><BarChart data={semaines} margin={{ top: 8, right: 8, left: -18, bottom: 0 }}>
            <CartesianGrid vertical={false} stroke="#e4e2d6" /><XAxis dataKey="s" tickLine={false} axisLine={false} fontSize={13} /><YAxis tickLine={false} axisLine={false} fontSize={13} allowDecimals={false} />
            <Tooltip cursor={{ fill: '#f1f0e8' }} /><Legend iconType="circle" wrapperStyle={{ fontSize: 13 }} />
            {categories.map((c, i) => <Bar key={c} dataKey={c} stackId="a" fill={COULEURS[i]} />)}
          </BarChart></ResponsiveContainer>
        </State>
        {me === 'commercant1' && <p className="note">Les 8 semaines passées sont des données de démonstration.</p>}
      </section>
      <section className="panneau"><div className="titre-sec"><h2>Dernières demandes de dons</h2><Link to="/dons">Gérer les dons</Link></div>
        <TableauDons dons={plusRecents(dons)} offres={offres} vide="Aucune demande sur vos offres pour l'instant." /></section>
    </>)
}

function TableauAssociation() {
  const my = useMyAssociation()
  const id = my.assocId
  const impact = useApi(() => donationsApi.impact(id), [id], !!id).data
  const dons = asList(useApi(() => donationsApi.list({ associationId: id }), [id], !!id).data)
  const besoins = asList(useApi(() => donationsApi.needs({ associationId: id }), [id], !!id).data)
  const offres = asList(useApi(offersApi.list, []).data)
  const evenements = asList(useApi(eventsApi.list, []).data).filter((e) => e.associationId === id && new Date(e.dateDebut) > new Date())
  if (!id) return <div className="etat"><p>Choisissez ou créez votre association pour voir votre bilan.</p><Link className="btn" to="/dons">Besoins et dons</Link></div>
  return (
    <>
      <p className="ligne-asso">{my.assoc.nom} <Badge value={my.assoc.verifiee ? 'ACCEPTE' : 'DEMANDE'} label={my.assoc.verifiee ? 'Vérifiée' : 'En attente de vérification'} /></p>
      {impact && <>
        <Kpis valeurs={[['Dons reçus', impact.donsRecus], ['Unités sauvées', impact.quantiteSauvee], ['CO2 évité (estimation)', `${impact.co2EviteKg.toLocaleString('fr-FR')} kg`], ['Dons en cours', impact.donsEnCours]]} />
        <p className="note">{impact.methode}.</p></>}
      <div className="deux">
        <section className="panneau"><div className="titre-sec"><h2>Mes besoins</h2><Link to="/dons">Gérer</Link></div>
          {besoins.length ? <ul className="ingredients">{besoins.map((b) => <li key={b.id}><span>{b.categorie} <span className="muted">x {b.quantite}</span></span><Badge value={b.urgence} /></li>)}</ul> : <p className="muted">Aucun besoin déclaré.</p>}</section>
        <section className="panneau"><div className="titre-sec"><h2>Mes événements</h2><Link to="/evenements">Voir</Link></div>
          {evenements.length ? <ul className="ingredients">{evenements.map((e) => <li key={e.id}><Link to={`/evenements/${e.id}`}>{e.titre}</Link><span className="muted">{fmt(e.dateDebut)}</span></li>)}</ul> : <p className="muted">Aucun événement à venir.</p>}</section>
      </div>
      <section className="panneau"><h2>Mes derniers dons</h2><TableauDons dons={plusRecents(dons)} offres={offres} vide="Aucun don pour l'instant. Demandez-en un depuis les offres gratuites." /></section>
    </>)
}

function TableauAdmin() {
  const offres = asList(useApi(offersApi.list, []).data)
  const dons = asList(useApi(() => donationsApi.list(), []).data)
  const assos = useApi(donationsApi.associations, [])
  const evenements = asList(useApi(eventsApi.list, []).data)
  const populaires = asList(useApi(() => articlesApi.populaires(5), []).data)
  const aVerifier = asList(assos.data).filter((a) => !a.verifiee)
  const statuts = [['Disponibles', 'DISPONIBLE'], ['Réservées', 'RESERVEE'], ['Expirées', 'EXPIREE'], ['Annulées', 'ANNULEE']].map(([nom, s]) => ({ nom, Offres: compter(offres, 'statutOffre', s) }))
  return (
    <>
      <Kpis valeurs={[['Offres', offres.length], ['Dons reçus', compter(dons, 'statut', 'RECU')], ['Événements ouverts', compter(evenements, 'statut', 'OUVERT', 'COMPLET')], ['Associations à vérifier', aVerifier.length, aVerifier.length > 0]]} />
      <div className="deux">
        <section className="panneau"><h2>Associations à vérifier</h2>
          {aVerifier.length ? <ul className="ingredients">{aVerifier.slice(0, 8).map((a) => <li key={a.id}><span>{a.nom}<br /><span className="muted petit">{a.adresse}</span></span><button className="btn petit" onClick={() => run(donationsApi.verifyAssociation(a.id), assos.reload, `${a.nom} est vérifiée`)}>Vérifier</button></li>)}</ul> : <p className="muted">Tout est à jour.</p>}</section>
        <section className="panneau"><h2>Offres par statut</h2>
          <ResponsiveContainer width="100%" height={220}><BarChart data={statuts} layout="vertical" margin={{ left: 12, right: 24 }}><XAxis type="number" hide allowDecimals={false} /><YAxis type="category" dataKey="nom" width={88} tickLine={false} axisLine={false} fontSize={14} /><Tooltip cursor={{ fill: '#f1f0e8' }} /><Bar dataKey="Offres" fill="#245C45" barSize={22} label={{ position: 'right', fontSize: 14 }} /></BarChart></ResponsiveContainer></section>
      </div>
      <div className="deux">
        <section className="panneau"><h2>Derniers dons</h2><TableauDons dons={plusRecents(dons)} offres={offres} vide="Aucun don pour l'instant." /></section>
        <section className="panneau"><h2>Articles les plus aimés</h2><ol className="ingredients">{populaires.map((a) => <li key={a.id}><Link to={`/blog/${a.id}`}>{a.titre}</Link><span className="muted">{a.nbLikes} j'aime</span></li>)}</ol></section>
      </div>
      <p className="note">Pour donner le rôle Commerçant ou Association à un inscrit : Keycloak, realm refood, Users, onglet Role mapping.</p>
    </>)
}

export default function Dashboard() {
  const vue = hasRole('ADMIN') ? <TableauAdmin /> : hasRole('COMMERCANT') ? <TableauCommercant /> : <TableauAssociation />
  return (
    <>
      <PageHead title={`Bonjour, ${profile().nom}`} sousTitre="Voici l'essentiel de votre activité">{hasRole('COMMERCANT') && <Link className="btn" to="/offres">Publier une offre</Link>}</PageHead>
      {vue}
    </>)
}
