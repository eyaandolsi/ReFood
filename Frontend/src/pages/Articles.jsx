import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, Clock, Heart } from 'lucide-react'
import { articlesApi } from '../api'
import { useApi, asList, run, State, Badge, Form, PageHead, Photo, fmtJour, relatif, confirmer, typo } from '../components/ui.jsx'
import { CarteArticle } from '../components/Cartes.jsx'
import { hasRole, isLoggedIn, login, username } from '../auth.js'

export default function Articles() {
  const isAdmin = hasRole('ADMIN')
  // Les non-administrateurs ne voient que les articles publiés
  const api = useApi(() => articlesApi.list(isAdmin ? undefined : { statut: 'PUBLIE' }), [isAdmin])
  const cats = useApi(articlesApi.categories, [])
  const [open, setOpen] = useState(false)
  const [q, setQ] = useState('')
  const [cat, setCat] = useState('')
  const [tri, setTri] = useState('recents')
  const items = asList(api.data)
    .filter((a) => `${a.titre} ${a.contenu}`.toLowerCase().includes(q.toLowerCase()) && (!cat || String(a.categorieId) === cat))
    .sort((a, b) => (tri === 'aimes' ? b.nbLikes - a.nbLikes : new Date(b.creeLe) - new Date(a.creeLe)))
  const creer = (d) => run(articlesApi.create({ titre: d.titre, contenu: d.contenu, urlImage: d.urlImage || null, categorieId: +d.categorieId, auteurId: username() }),
    () => { setOpen(false); api.reload() }, 'Brouillon enregistré')
  return (
    <>
      <PageHead title="Blog" sousTitre="Conseils pour moins jeter et mieux cuisiner">
        {isAdmin && <button className="btn" aria-expanded={open} onClick={() => setOpen(!open)}>{open ? 'Fermer' : 'Écrire un article'}</button>}
      </PageHead>
      {open && isAdmin && (
        <div className="panneau"><h2>Nouvel article</h2><Form submit="Enregistrer le brouillon" onSubmit={creer}
          fields={[
            { name: 'titre', label: 'Titre', required: true },
            { name: 'categorieId', label: 'Catégorie', options: asList(cats.data).map((c) => ({ value: c.id, label: c.nom })), required: true },
            { name: 'urlImage', label: 'Photo (adresse, facultatif)', exemple: '/images/frigo.jpg ou https://…' },
            { name: 'contenu', label: 'Contenu (une ligne vide entre les paragraphes)', type: 'textarea', required: true },
          ]} /></div>
      )}
      <div className="filtres">
        <input type="search" aria-label="Rechercher un article" placeholder="Rechercher" value={q} onChange={(e) => setQ(e.target.value)} />
        <select aria-label="Catégorie" value={cat} onChange={(e) => setCat(e.target.value)}><option value="">Toutes les catégories</option>{asList(cats.data).map((c) => <option key={c.id} value={c.id}>{c.nom}</option>)}</select>
        <select aria-label="Trier" value={tri} onChange={(e) => setTri(e.target.value)}><option value="recents">Plus récents</option><option value="aimes">Plus aimés</option></select>
      </div>
      <State {...api} empty={!items.length} vide="Aucun article ne correspond à votre recherche.">
        <div className="grid">{items.map((a) => (
          <CarteArticle key={a.id} a={a}>
            {isAdmin && a.statut === 'BROUILLON' && <button className="btn petit" onClick={() => run(articlesApi.action(a.id, 'publish'), api.reload, 'Article publié')}>Publier</button>}
            {isAdmin && a.statut === 'PUBLIE' && <button className="lien" onClick={async () => { if (await confirmer(`Archiver « ${a.titre} » ?`, 'Archiver')) run(articlesApi.action(a.id, 'archive'), api.reload, 'Article archivé') }}>Archiver</button>}
          </CarteArticle>))}</div>
      </State>
    </>
  )
}

export function ArticleDetail() {
  const { id } = useParams()
  const me = username()
  const api = useApi(() => articlesApi.get(id), [id])
  const com = useApi(() => articlesApi.comments(id), [id])
  const a = api.data
  const maj = () => { com.reload(); api.reload() }

  // Un seul bouton : si l'article est déjà aimé (409), on retire le « j'aime »
  const aimer = async () => {
    if (!isLoggedIn()) { login(); return }
    try { await articlesApi.like(id, me); api.reload() } catch (e) {
      run(e.response?.status === 409 ? articlesApi.unlike(id, me) : Promise.reject(e), api.reload)
    }
  }

  if (!a) return <State {...api} empty={false}><p className="muted">Chargement…</p></State>
  return (
    <article className="lecture">
      <Link to="/blog" className="retour"><ArrowLeft size={16} aria-hidden="true" />Tous les articles</Link>
      <div className="couverture"><Photo src={a.urlImage} /></div>
      <h1>{typo(a.titre)}</h1>
      <p className="infos"><span>{a.categorieNom}</span><span>{fmtJour(a.creeLe)}</span><span><Clock size={15} aria-hidden="true" />{a.tempsLecture} min de lecture</span>{a.statut !== 'PUBLIE' && <Badge value={a.statut} />}</p>
      <div className="texte">{a.contenu.split(/\n\s*\n/).map((p, i) => <p key={i}>{typo(p)}</p>)}</div>
      <button className="btn alt" onClick={aimer}><Heart size={17} aria-hidden="true" />J'aime ({a.nbLikes})</button>

      <h2>Commentaires ({a.nbCommentaires})</h2>
      <State {...com} empty={!asList(com.data).length} vide="Soyez le premier à commenter.">
        <ul className="commentaires">{asList(com.data).map((c) => (
          <li key={c.id}><span className="avatar" aria-hidden="true">{c.auteurId[0].toUpperCase()}</span>
            <div><b>{c.auteurId}</b> <span className="muted petit">{relatif(c.creeLe)}</span><p>{c.contenu}</p>
              {c.auteurId === me && <button className="lien danger" onClick={async () => { if (await confirmer('Supprimer votre commentaire ?', 'Supprimer')) run(articlesApi.deleteComment(c.id, me), maj, 'Commentaire supprimé') }}>Supprimer</button>}</div>
          </li>))}</ul>
      </State>
      {isLoggedIn()
        ? <Form submit="Commenter" onSubmit={(d) => run(articlesApi.addComment(id, { contenu: d.contenu, auteurId: me }), maj, 'Commentaire publié')}
          fields={[{ name: 'contenu', label: 'Votre commentaire', type: 'textarea', max: 2000, required: true }]} />
        : <button className="btn" onClick={login}>Se connecter pour commenter</button>}
    </article>
  )
}
