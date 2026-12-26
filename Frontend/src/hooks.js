import { useEffect, useState } from 'react'
import { donationsApi } from './api'
import { username } from './auth.js'
import { asList } from './components/ui.jsx'

// Association représentée par l'utilisateur connecté.
// - si le backend fournit proprietaireId (recommandé), elle est détectée automatiquement ;
// - sinon l'utilisateur choisit sa fiche dans la liste (mémorisé dans le navigateur).
export function useMyAssociation(enabled = true) {
  const key = `refood-assoc-${username()}`
  const [associations, setAssociations] = useState([])
  const [chosen, setChosen] = useState(() => localStorage.getItem(key) || '')
  const reload = () => donationsApi.associations().then((r) => setAssociations(asList(r.data))).catch(() => {})
  useEffect(() => { if (enabled) reload() }, [enabled])
  const owned = associations.find((a) => a.proprietaireId && a.proprietaireId === username())
  const current = owned ? String(owned.id) : chosen
  const choose = (v) => { localStorage.setItem(key, v); setChosen(v) }
  return { associations, assocId: current ? Number(current) : null, choose, locked: !!owned, reload }
}
