import { Routes, Route } from 'react-router-dom'
import { Layout } from './components/ui.jsx'
import Home from './pages/Home.jsx'
import Offers from './pages/Offers.jsx'
import Donations from './pages/Donations.jsx'
import Events from './pages/Events.jsx'
import Articles from './pages/Articles.jsx'
import Recipes from './pages/Recipes.jsx'
import Intelligence from './pages/Intelligence.jsx'

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<Home />} />
        <Route path="offres" element={<Offers />} />
        <Route path="dons" element={<Donations />} />
        <Route path="evenements" element={<Events />} />
        <Route path="blog" element={<Articles />} />
        <Route path="recettes" element={<Recipes />} />
        <Route path="intelligence" element={<Intelligence />} />
        <Route path="*" element={<p className="wrap">Page introuvable.</p>} />
      </Route>
    </Routes>
  )
}
