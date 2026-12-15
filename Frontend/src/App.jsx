import { Routes, Route } from 'react-router-dom'
import { PublicLayout, AppLayout } from './components/Layouts.jsx'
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
      <Route element={<AppLayout />}>
        <Route path="dashboard" element={<Dashboard />} />
        <Route path="offres" element={<Offers />} />
        <Route path="dons" element={<Donations />} />
        <Route path="evenements" element={<Events />} />
        <Route path="blog" element={<Articles />} />
        <Route path="recettes" element={<Recipes />} />
        <Route path="intelligence" element={<Intelligence />} />
        <Route path="*" element={<p>Page introuvable.</p>} />
      </Route>
    </Routes>
  )
}
