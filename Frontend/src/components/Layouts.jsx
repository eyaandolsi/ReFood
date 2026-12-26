import { Link, NavLink, Outlet } from 'react-router-dom'
import { LayoutDashboard, Apple, HeartHandshake, CalendarDays, Newspaper, ChefHat, Sparkles, Search, Bell, Leaf, LogOut } from 'lucide-react'
import { isLoggedIn, login, logout, mainRole, username } from '../auth.js'
import { ROLE_LABELS } from '../constants.js'

const Logo = ({ to = '/' }) => <Link to={to} className="logo"><Leaf size={24} />Re<b>Food</b></Link>

export function PublicLayout() {
  const logged = isLoggedIn()
  const space = (mainRole() || 'CITOYEN') === 'CITOYEN' ? '/offres' : '/dashboard'
  return (
    <>
      <header className="nav">
        <Logo />
        <Link className="h" to="/offres">Offres</Link><Link className="h" to="/evenements">Événements</Link>
        <Link className="h" to="/recettes">Recettes</Link><Link className="h" to="/blog">Blog</Link>
        {logged ? (
          <>
            <Link className="btn" to={space}>Mon espace</Link>
            <button className="btn alt" onClick={logout}>Déconnexion</button>
          </>
        ) : (
          <button className="btn" onClick={login}>Se connecter</button>
        )}
      </header>
      <Outlet />
      <footer className="foot">ReFood · Moins de gaspillage, plus de solidarité</footer>
    </>
  )
}

const I = (Icon) => <Icon size={18} />
// Menu selon le rôle du jeton : [chemin, libellé, icône]
const MENUS = {
  CITOYEN: [['/offres', 'Offres', Apple], ['/recettes', 'Recettes', ChefHat], ['/evenements', 'Événements', CalendarDays], ['/blog', 'Blog', Newspaper]],
  COMMERCANT: [['/dashboard', 'Dashboard', LayoutDashboard], ['/offres', 'Mes offres', Apple], ['/dons', 'Dons', HeartHandshake], ['/recettes', 'Recettes', ChefHat], ['/evenements', 'Événements', CalendarDays], ['/intelligence', 'Food Intelligence', Sparkles]],
  ASSOCIATION: [['/dashboard', 'Dashboard', LayoutDashboard], ['/dons', 'Besoins & dons', HeartHandshake], ['/offres', 'Offres gratuites', Apple], ['/evenements', 'Événements', CalendarDays], ['/intelligence', 'Food Intelligence', Sparkles]],
  ADMIN: [['/dashboard', 'Dashboard', LayoutDashboard], ['/offres', 'Offres', Apple], ['/dons', 'Dons', HeartHandshake], ['/evenements', 'Événements', CalendarDays], ['/blog', 'Articles', Newspaper], ['/recettes', 'Recettes', ChefHat], ['/intelligence', 'Food Intelligence', Sparkles]],
}

export function AppLayout() {
  const role = mainRole() || 'CITOYEN'
  const name = username() || ''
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
          <span className="muted">{name} · {ROLE_LABELS[role]}</span>
          <Bell size={20} /><div className="avatar">{(name[0] || 'R').toUpperCase()}</div>
          <button className="btn alt" onClick={logout} title="Se déconnecter"><LogOut size={16} /></button>
        </div>
        <main className="wrap"><Outlet /></main>
      </div>
    </div>
  )
}

// Pages communes : menu latéral si connecté, en-tête public sinon
export const ShellLayout = () => (isLoggedIn() ? <AppLayout /> : <PublicLayout />)
