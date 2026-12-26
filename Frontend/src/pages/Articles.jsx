import { useState } from 'react'
import { articlesApi } from '../api'
import { useApi, asList, run, State, Badge, Form, PageHead, fmt } from '../components/ui.jsx'
import { hasRole, isLoggedIn, login, username } from '../auth.js'

function ArticleCard({ a, reload, isAdmin }) {
  const [open, setOpen] = useState(false)
  const comments = useApi(() => articlesApi.comments(a.id), [a.id, open], open)
  const me = username()
  return (
    <article className="card">
      <Badge value={a.statut} /><h3>{a.titre}</h3>
      {a.categorieNom && <span className="pill">{a.categorieNom}</span>}
      <p>{a.contenu?.slice(0, 160)}…</p>
      <div className="row">
        <button className="btn alt" onClick={() => (isLoggedIn() ? run(articlesApi.like(a.id, me), reload) : login())}>👍 {a.nbLikes ?? 0}</button>
        {isLoggedIn() && <button className="btn alt" onClick={() => run(articlesApi.unlike(a.id, me), reload)}>Retirer mon like</button>}
        <button className="btn alt" onClick={() => setOpen(!open)}>💬 Commentaires ({a.nbCommentaires ?? 0})</button>
        {isAdmin && a.statut === 'BROUILLON' && <button className="btn alt" onClick={() => run(articlesApi.action(a.id, 'publish'), reload)}>Publier</button>}
        {isAdmin && a.statut === 'PUBLIE' && <button className="btn alt" onClick={() => run(articlesApi.action(a.id, 'archive'), reload)}>Archiver</button>}
      </div>
      {open && (
        <div>
          <State loading={comments.loading} error={comments.error} empty={!asList(comments.data).length}>
            {asList(comments.data).map((c) => (
              <p key={c.id}><b>{c.auteurId}</b> · {fmt(c.creeLe)}<br />{c.contenu}
                {c.auteurId === me && <> <button className="btn alt" onClick={() => run(articlesApi.deleteComment(c.id, me), () => { comments.reload(); reload() })}>Supprimer</button></>}
              </p>))}
          </State>
          {isLoggedIn()
            ? <Form submit="Commenter" onSubmit={(d) => run(articlesApi.addComment(a.id, { contenu: d.contenu, auteurId: me }), () => { comments.reload(); reload() })}
              fields={[{ name: 'contenu', label: 'Votre commentaire', type: 'textarea', required: true }]} />
            : <button className="btn" onClick={login}>Se connecter pour commenter</button>}
        </div>
      )}
    </article>
  )
}

export default function Articles() {
  const isAdmin = hasRole('ADMIN')
  // Les non-administrateurs ne voient que les articles publiés
  const { data, loading, error, reload } = useApi(() => articlesApi.list(isAdmin ? undefined : { statut: 'PUBLIE' }), [isAdmin])
  const cats = useApi(articlesApi.categories, [], isAdmin)
  const [open, setOpen] = useState(false)
  const items = asList(data)
  return (
    <>
      <PageHead title="Blog anti-gaspillage">
        {isAdmin && <button className="btn" onClick={() => setOpen(!open)}>+ Écrire un article</button>}
      </PageHead>
      {open && isAdmin && (
        <div className="card"><Form submit="Enregistrer le brouillon"
          onSubmit={(d) => run(articlesApi.create({ titre: d.titre, contenu: d.contenu, urlImage: d.urlImage || null, categorieId: +d.categorieId, auteurId: username() }), () => { setOpen(false); reload() })}
          fields={[
            { name: 'titre', label: 'Titre', required: true },
            { name: 'categorieId', label: 'Catégorie', options: asList(cats.data).map((c) => ({ value: c.id, label: c.nom })), required: true },
            { name: 'urlImage', label: "URL de l'image" },
            { name: 'contenu', label: 'Contenu', type: 'textarea', required: true },
          ]} /></div>
      )}
      <State loading={loading} error={error} empty={!items.length}>
        <div className="grid">{items.map((a) => <ArticleCard key={a.id} a={a} reload={reload} isAdmin={isAdmin} />)}</div>
      </State>
    </>
  )
}
