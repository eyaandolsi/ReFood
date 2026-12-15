import { useState } from 'react'
import { Link, NavLink, Outlet } from 'react-router-dom'
import { LayoutDashboard, Apple, HeartHandshake, CalendarDays, Newspaper, ChefHat, Sparkles, Search, Bell, Leaf } from 'lucide-react'

const Logo = ({ to = '/' }) => <Link to={to} className="logo"><Leaf size={24} />Re<b>Food</b></Link>

export function PublicLayout() {
  return (
    <>
      <header className="nav">
        <Logo />
        <Link className="h" to="/offres">Offres</Link><Link className="h" to="/evenements">Événements</Link>
        <Link className="h" to="/recettes">Recettes</Link><Link className="h" to="/blog">Blog</Link>
        <Link className="btn" to="/dashboard">Mon espace</Link>
      </header>
      <Outlet />
      <footer className="foot">ReFood · Moins de gaspillage, plus de solidarité</footer>
    </>
  )
}

const I = (Icon) => <Icon size={18} />
// Menu selon le rôle : [chemin, libellé, icône]
const MENUS = {
  CITOYEN: [['/offres', 'Offres', Apple], ['/recettes', 'Recettes', ChefHat], ['/evenements', 'Événements', CalendarDays], ['/blog', 'Blog', Newspaper]],
  COMMERCANT: [['/dashboard', 'Dashboard', LayoutDashboard], ['/offres', 'Mes offres', Apple], ['/dons', 'Dons', HeartHandshake], ['/evenements', 'Événements', CalendarDays], ['/intelligence', 'Food Intelligence', Sparkles]],
  ASSOCIATION: [['/dashboard', 'Dashboard', LayoutDashboard], ['/dons', 'Besoins & dons', HeartHandshake], ['/offres', 'Offres gratuites', Apple], ['/evenements', 'Événements', CalendarDays]],
  ADMIN: [['/dashboard', 'Dashboard', LayoutDashboard], ['/offres', 'Offres', Apple], ['/dons', 'Dons', HeartHandshake], ['/evenements', 'Événements', CalendarDays], ['/blog', 'Articles', Newspaper], ['/recettes', 'Recettes', ChefHat], ['/intelligence', 'Food Intelligence', Sparkles]],
}
export const useRole = () => {
  const [role, setRole] = useState(() => localStorage.getItem('refood-role') || 'COMMERCANT')
  return [role, (r) => { localStorage.setItem('refood-role', r); setRole(r) }]
}

export function AppLayout() {
  const [role, setRole] = useRole()
  return (
    <div className="app">
      <aside className="side">
        <Logo /><small>MENU</small>
        {MENUS[role].map(([to, t, Icon]) => <NavLink key={to} to={to}>{I(Icon)}{t}</NavLink>)}
      </aside>
      <div className="content">
        <div className="top">
          <div className="search"><Search size={16} /><input placeholder="Rechercher une offre, une recette…" /></div>
          <span style={{ flex: 1 }} />
          {/* Sélecteur de rôle de démonstration, en attendant l'authentification JWT */}
          <select value={role} onChange={(e) => setRole(e.target.value)} aria-label="Rôle">
            <option value="CITOYEN">Citoyen</option><option value="COMMERCANT">Commerçant</option><option value="ASSOCIATION">Association</option><option value="ADMIN">Admin</option>
          </select>
          <Bell size={20} /><div className="avatar">R</div>
        </div>
        <main className="wrap"><Outlet /></main>
      </div>
    </div>
  )
}
