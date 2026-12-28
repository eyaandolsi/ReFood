import { lazy, Suspense, useEffect } from 'react'
import { Link, Routes, Route, useLocation } from 'react-router-dom'
import { PublicLayout, ShellLayout } from './components/Layouts.jsx'
import { Messages, RequireRole } from './components/ui.jsx'
import Home from './pages/Home.jsx'
import Offers, { OfferDetail } from './pages/Offers.jsx'
import Orders from './pages/Orders.jsx'
import Donations from './pages/Donations.jsx'
import Events, { EventDetail } from './pages/Events.jsx'
import Articles, { ArticleDetail } from './pages/Articles.jsx'
import Recipes, { RecipeDetail } from './pages/Recipes.jsx'
import Intelligence from './pages/Intelligence.jsx'

// Les graphiques sont lourds : on ne les charge qu'avec le tableau de bord
const Dashboard = lazy(() => import('./pages/Dashboard.jsx'))
const PRO = ['COMMERCANT', 'ASSOCIATION', 'ADMIN']

function EnHautDePage() {
  const { pathname } = useLocation()
  useEffect(() => { window.scrollTo(0, 0) }, [pathname])
  return null
}

export default function App() {
  return (
    <>
      <EnHautDePage />
      <Messages />
      <Suspense fallback={<p className="wrap muted">Chargement…</p>}>
        <Routes>
          <Route element={<PublicLayout />}><Route index element={<Home />} /></Route>
          <Route element={<ShellLayout />}>
            {/* pages publiques (consultation sans connexion) */}
            <Route path="offres" element={<Offers />} />
            <Route path="offres/:id" element={<OfferDetail />} />
            <Route path="evenements" element={<Events />} />
            <Route path="evenements/:id" element={<EventDetail />} />
            <Route path="blog" element={<Articles />} />
            <Route path="blog/:id" element={<ArticleDetail />} />
            <Route path="recettes" element={<Recipes />} />
            <Route path="recettes/:id" element={<RecipeDetail />} />
            {/* pages protégées par rôle */}
            <Route path="dashboard" element={<RequireRole roles={PRO}><Dashboard /></RequireRole>} />
            <Route path="commandes" element={<RequireRole roles={['CITOYEN', 'COMMERCANT', 'ADMIN']}><Orders /></RequireRole>} />
            <Route path="dons" element={<RequireRole roles={PRO}><Donations /></RequireRole>} />
            <Route path="intelligence" element={<RequireRole roles={PRO}><Intelligence /></RequireRole>} />
            <Route path="*" element={<div className="etat"><h1>Page introuvable</h1><p>Cette adresse n'existe pas ou plus.</p><Link className="btn" to="/">Retour à l'accueil</Link></div>} />
          </Route>
        </Routes>
      </Suspense>
    </>
  )
}
