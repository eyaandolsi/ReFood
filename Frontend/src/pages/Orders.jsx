import { Link } from 'react-router-dom'
import { offersApi } from '../api'
import { useApi, asList, run, State, Badge, PageHead, Photo, confirmer, dinars, fmtJour } from '../components/ui.jsx'
import { hasRole } from '../auth.js'

// Actions possibles selon le statut : le commerçant confirme puis remet la commande, le client peut annuler avant la confirmation
const SUITE = { EN_ATTENTE: ['CONFIRMEE', 'Confirmer', 'Commande confirmée'], CONFIRMEE: ['LIVREE', 'Marquer retirée', 'Commande retirée'] }

export default function Orders() {
  const admin = hasRole('ADMIN')
  const vendeur = admin || hasRole('COMMERCANT')
  const commandes = useApi(admin ? offersApi.commandes : offersApi.mesCommandes, [])
  const items = asList(commandes.data).sort((a, b) => (vendeur && (b.statut === 'EN_ATTENTE') - (a.statut === 'EN_ATTENTE')) || new Date(b.dateCommande) - new Date(a.dateCommande))
  const changer = (c, statut, message) => run(offersApi.statutCommande(c.id, statut), commandes.reload, message)
  const annuler = async (c) => { if (await confirmer('Annuler cette commande ?', 'Annuler la commande')) changer(c, 'ANNULEE', 'Commande annulée, le stock est rendu') }

  return (
    <>
      <PageHead title={vendeur ? 'Commandes' : 'Mes commandes'} sousTitre={vendeur ? 'Commandes des citoyens sur les offres payantes' : 'Suivez vos commandes jusqu\'au retrait'} />
      <State {...commandes} empty={!items.length} vide={vendeur ? 'Aucune commande reçue pour le moment.' : "Vous n'avez pas encore commandé."}>
        <ul className="dons">{items.map((c) => {
          const suite = vendeur && SUITE[c.statut]
          const annulable = c.statut === 'EN_ATTENTE' || (vendeur && c.statut === 'CONFIRMEE')
          return (
            <li key={c.id}>
              <div className="vignette"><Photo src={c.offre?.urlImage} /></div>
              <div className="don-texte"><h3>{c.offre ? <Link to={`/offres/${c.offre.id}`}>{c.offre.titre}</Link> : `Commande n° ${c.id}`}</h3>
                <p>{c.quantite && `${c.quantite} × ${dinars(c.montantTotal / c.quantite)}, `}total {dinars(c.montantTotal)}</p>
                <p>Commandée le {fmtJour(c.dateCommande)}{vendeur && c.clientId && ` par ${c.clientId}`}</p></div>
              <Badge value={c.statut} />
              <div className="row">
                {suite && <button className="btn petit" onClick={() => changer(c, suite[0], suite[2])}>{suite[1]}</button>}
                {annulable && <button className="lien danger" onClick={() => annuler(c)}>Annuler</button>}</div>
            </li>)
        })}</ul>
      </State>
      {!vendeur && !commandes.loading && !items.length && <Link className="btn" to="/offres?type=OFFRE_PAYANTE">Voir les offres à commander</Link>}
    </>
  )
}
