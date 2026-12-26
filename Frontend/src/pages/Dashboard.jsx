import { Link } from 'react-router-dom'
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, PieChart, Pie, Cell } from 'recharts'
import { offersApi, donationsApi } from '../api'
import { useApi, asList, Badge, PageHead } from '../components/ui.jsx'
import { hasRole } from '../auth.js'
import { useMyAssociation } from '../hooks.js'

// Les KPI et le donut viennent de l'API ; l'évolution hebdomadaire est un EXEMPLE (pas d'endpoint d'agrégation pour l'instant)
const WEEKS = [['S1', 12], ['S2', 18], ['S3', 9], ['S4', 22], ['S5', 27], ['S6', 19]].map(([s, v]) => ({ s, v }))
const COLORS = ['#245C45', '#F29A62', '#c9c7b8']

export default function Dashboard() {
  const onlyAssoc = hasRole('ASSOCIATION') && !hasRole('ADMIN')
  const my = useMyAssociation(onlyAssoc)
  const offers = asList(useApi(offersApi.list, []).data)
  const ready = !onlyAssoc || !!my.assocId
  const dons = asList(useApi(() => donationsApi.list(onlyAssoc ? { associationId: my.assocId } : undefined), [my.assocId, onlyAssoc], ready).data)
  const count = (l, k, v) => l.filter((x) => x[k] === v).length
  const pie = [['Disponibles', count(offers, 'statutOffre', 'DISPONIBLE')], ['Réservées', count(offers, 'statutOffre', 'RESERVEE')], ['Expirées', count(offers, 'statutOffre', 'EXPIREE')]].map(([name, value]) => ({ name, value }))
  const kpis = [['Offres publiées', offers.length], ['Offres réservées', pie[1].value], ['Dons reçus / envoyés', dons.length], ['Dons acceptés', count(dons, 'statut', 'ACCEPTE')]]
  return (
    <>
      <PageHead title="Dashboard">{hasRole('COMMERCANT', 'ADMIN') && <Link className="btn" to="/offres">+ Nouvelle offre</Link>}</PageHead>
      {onlyAssoc && !my.assocId && <p className="muted">Choisissez votre association dans « Besoins &amp; dons » pour voir vos dons.</p>}
      <div className="kpis">{kpis.map(([l, v]) => <div className="kpi" key={l}><b>{v}</b><span>{l}</span></div>)}</div>
      <div className="charts">
        <div className="card"><h3>Surplus publiés par semaine</h3>
          <ResponsiveContainer width="100%" height={240}><BarChart data={WEEKS}><XAxis dataKey="s" tickLine={false} axisLine={false} /><YAxis width={30} tickLine={false} axisLine={false} /><Tooltip /><Bar dataKey="v" name="Surplus" fill="#245C45" radius={[8, 8, 0, 0]} /></BarChart></ResponsiveContainer>
          <span className="note">Données d'exemple.</span></div>
        <div className="card"><h3>Statut des offres</h3>
          <ResponsiveContainer width="100%" height={240}><PieChart><Pie data={pie} dataKey="value" innerRadius={55} outerRadius={85} paddingAngle={3}>{pie.map((_, i) => <Cell key={i} fill={COLORS[i]} />)}</Pie><Tooltip /></PieChart></ResponsiveContainer>
          <span className="note">■ Disponibles · ■ Réservées · ■ Expirées</span></div>
      </div>
      <div className="card"><h3>Derniers dons</h3>
        {dons.length ? <table><thead><tr><th>Offre</th><th>Quantité</th><th>Statut</th></tr></thead><tbody>
          {dons.slice(0, 5).map((d) => <tr key={d.id}><td>#{d.offreId}</td><td>{d.quantite}</td><td><Badge value={d.statut} /></td></tr>)}</tbody></table>
          : <p className="muted">Aucun don pour le moment.</p>}
      </div>
      <p className="note">Pour Food Intelligence, les prédictions sont des estimations, pas des certitudes.</p>
    </>
  )
}
