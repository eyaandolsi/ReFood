import { useEffect, useState } from 'react'
import { donationsApi } from './api'
import { username } from './auth.js'
import { asList } from './components/ui.jsx'

// Association représentée par l'utilisateur connecté.
// - les fiches dont il est propriétaire (proprietaireId) sont proposées en premier, la plus ancienne vérifiée par défaut ;
// - s'il n'en a aucune, il choisit sa fiche dans la liste (choix mémorisé dans le navigateur).
export function useMyAssociation(enabled = true) {
  const key = `refood-assoc-${username()}`
  const lire = () => { try { return localStorage.getItem(key) || '' } catch { return '' } }
  const [associations, setAssociations] = useState([])
  const [chosen, setChosen] = useState(lire)
  const reload = () => donationsApi.associations().then((r) => setAssociations(asList(r.data))).catch(() => {})
  useEffect(() => { if (enabled) reload() }, [enabled])
  const miennes = associations.filter((a) => a.proprietaireId === username())
  const choix = miennes.length ? miennes : associations
  const parDefaut = miennes.find((a) => a.verifiee) ?? miennes[0]
  const current = choix.find((a) => String(a.id) === chosen) ?? parDefaut
  const choose = (v) => { try { localStorage.setItem(key, v) } catch { /* navigation privée */ } setChosen(v) }
  return { associations, choix, assoc: current ?? null, assocId: current?.id ?? null, choose, locked: miennes.length === 1, reload }
}
