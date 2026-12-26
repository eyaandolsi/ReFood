import { Routes, Route } from 'react-router-dom'
import { PublicLayout, ShellLayout } from './components/Layouts.jsx'
import { RequireRole } from './components/ui.jsx'
import Home from './pages/Home.jsx'
import Dashboard from './pages/Dashboard.jsx'
import Offers from './pages/Offers.jsx'
import Donations from './pages/Donations.jsx'
import Events from './pages/Events.jsx'
import Articles from './pages/Articles.jsx'
import Recipes from './pages/Recipes.jsx'
import Intelligence from './pages/Intelligence.jsx'

export default function App() {
  return (
    <Routes>
      <Route element={<PublicLayout />}><Route index element={<Home />} /></Route>
      <Route element={<ShellLayout />}>
        {/* pages publiques (consultation sans connexion) */}
        <Route path="offres" element={<Offers />} />
        <Route path="evenements" element={<Events />} />
        <Route path="blog" element={<Articles />} />
        <Route path="recettes" element={<Recipes />} />
        {/* pages protégées par rôle */}
        <Route path="dashboard" element={<RequireRole roles={['COMMERCANT', 'ASSOCIATION', 'ADMIN']}><Dashboard /></RequireRole>} />
        <Route path="dons" element={<RequireRole roles={['COMMERCANT', 'ASSOCIATION', 'ADMIN']}><Donations /></RequireRole>} />
        <Route path="intelligence" element={<RequireRole roles={['COMMERCANT', 'ASSOCIATION', 'ADMIN']}><Intelligence /></RequireRole>} />
        <Route path="*" element={<p>Page introuvable.</p>} />
      </Route>
    </Routes>
  )
}
