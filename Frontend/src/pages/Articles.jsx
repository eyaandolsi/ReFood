import { useState } from 'react'
import { articlesApi } from '../api'
import { useApi, asList, run, State, Badge, Form, PageHead } from '../components/ui.jsx'
import { CURRENT_USER } from '../constants.js'

export default function Articles() {
  const { data, loading, error, reload } = useApi(articlesApi.list, [])
  const [open, setOpen] = useState(false)
  const items = asList(data)
  return (
    <>
      <PageHead title="Blog anti-gaspillage"><button className="btn" onClick={() => setOpen(!open)}>+ Écrire un article</button></PageHead>
      {open && (
        <div className="card"><Form submit="Enregistrer le brouillon" onSubmit={(d) => run(articlesApi.create({ ...d, auteurId: CURRENT_USER.id }), () => { setOpen(false); reload() })}
          fields={[{ name: 'titre', label: 'Titre', required: true }, { name: 'urlImage', label: "URL de l'image" }, { name: 'contenu', label: 'Contenu', type: 'textarea', required: true }]} /></div>
      )}
      <State loading={loading} error={error} empty={!items.length}>
        <div className="grid">{items.map((a) => (
          <article className="card" key={a.id}>
            <Badge value={a.statut} /><h3>{a.titre}</h3><p>{a.contenu?.slice(0, 160)}…</p>
            <div className="row">
              {a.statut === 'BROUILLON' && <button className="btn alt" onClick={() => run(articlesApi.action(a.id, 'publish'), reload)}>Publier</button>}
              {a.statut === 'PUBLIE' && <button className="btn alt" onClick={() => run(articlesApi.action(a.id, 'archive'), reload)}>Archiver</button>}
            </div>
          </article>))}</div>
      </State>
    </>
  )
}
