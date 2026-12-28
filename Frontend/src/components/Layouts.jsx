import { useEffect, useRef, useState } from 'react'
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { LayoutDashboard, Apple, HeartHandshake, CalendarDays, Newspaper, ChefHat, Sparkles, ShoppingBag, Search, Leaf, LogOut, KeyRound, Menu, X } from 'lucide-react'
import { changePassword, isLoggedIn, login, logout, mainRole, profile, register, username } from '../auth.js'
import { ROLE_LABELS } from '../constants.js'

const Logo = ({ to = '/' }) => <Link to={to} className="logo"><Leaf size={24} aria-hidden="true" /><span>Re<b>Food</b></span></Link>

// Messages affichés après un retour de Keycloak (voir auth.js)
const MESSAGES = {
  session: ['warn', 'Votre session a été fermée, reconnectez-vous. Si votre mot de passe a changé, utilisez le nouveau.'],
  bienvenue: ['ok', 'Bienvenue sur ReFood ! Votre compte est créé.'],
}

export function Bandeau() {
  const { search, pathname } = useLocation()
  const navigate = useNavigate()
  const params = new URLSearchParams(search)
  const cle = Object.keys(MESSAGES).find((k) => params.has(k))
  if (!cle || (cle !== 'session' && !isLoggedIn())) return null
  const [ton, texte] = MESSAGES[cle]
  return (
    <div className={`bandeau ${ton}`} role="status">
      <span>{texte}</span>
      {cle === 'session' && <button className="btn petit" onClick={login}>Se reconnecter</button>}
      <button className="icone" aria-label="Fermer le message" onClick={() => navigate(pathname, { replace: true })}><X size={18} /></button>
    </div>
  )
}

function MenuProfil() {
  const [ouvert, setOuvert] = useState(false)
  const ref = useRef(null)
  const { nom, email } = profile()
  useEffect(() => {
    const fermer = (e) => { if (e.key === 'Escape' || (e.type === 'mousedown' && !ref.current?.contains(e.target))) setOuvert(false) }
    document.addEventListener('mousedown', fermer); document.addEventListener('keydown', fermer)
    return () => { document.removeEventListener('mousedown', fermer); document.removeEventListener('keydown', fermer) }
  }, [])
  return (
    <div className="profil" ref={ref}>
      <button className="avatar" aria-label="Mon profil" aria-expanded={ouvert} onClick={() => setOuvert(!ouvert)}>{(nom?.[0] || 'R').toUpperCase()}</button>
      {ouvert && (
        <div className="profil-menu">
          <b>{nom}</b>
          <span className="muted">{username()}{email && <><br />{email}</>}</span>
          <span className="badge ok">{ROLE_LABELS[mainRole()] ?? 'Aucun rôle'}</span>
          <button onClick={changePassword}><KeyRound size={16} />Changer mon mot de passe</button>
          <button onClick={logout}><LogOut size={16} />Se déconnecter</button>
        </div>
      )}
    </div>
  )
}

const LIENS = [['/offres', 'Offres'], ['/evenements', 'Événements'], ['/recettes', 'Recettes'], ['/blog', 'Blog']]

export function PublicLayout() {
  const logged = isLoggedIn()
  const [menu, setMenu] = useState(false)
  const { pathname } = useLocation()
  useEffect(() => { setMenu(false) }, [pathname])
  const space = (mainRole() || 'CITOYEN') === 'CITOYEN' ? '/offres' : '/dashboard'
  return (
    <>
      <a className="saut" href="#contenu">Aller au contenu</a>
      <header className="nav">
        <Logo />
        <nav className={menu ? 'liens ouvert' : 'liens'} aria-label="Menu principal">
          {LIENS.map(([to, t]) => <NavLink key={to} to={to}>{t}</NavLink>)}
          {!logged && <button className="lien mobile" onClick={login}>Se connecter</button>}
        </nav>
        {logged
          ? <><Link className="btn petit" to={space}>Mon espace</Link><MenuProfil /></>
          : <><button className="btn alt petit" onClick={login}>Se connecter</button><button className="btn petit" onClick={register}>S'inscrire</button></>}
        <button className="icone burger" aria-label="Menu" aria-expanded={menu} onClick={() => setMenu(!menu)}>{menu ? <X /> : <Menu />}</button>
      </header>
      <Bandeau />
      <main id="contenu"><Outlet /></main>
      <footer className="foot">ReFood · Moins de gaspillage, plus de solidarité<br /><small>Projet étudiant Five Core. Données de démonstration, photos libres de droits.</small></footer>
    </>
  )
}

// Menu selon le rôle du jeton : [chemin, libellé, icône]
const DASH = ['/dashboard', 'Tableau de bord', LayoutDashboard]
const MENUS = {
  CITOYEN: [['/offres', 'Offres', Apple], ['/commandes', 'Mes commandes', ShoppingBag], ['/recettes', 'Recettes', ChefHat], ['/evenements', 'Événements', CalendarDays], ['/blog', 'Blog', Newspaper]],
  COMMERCANT: [DASH, ['/offres', 'Offres', Apple], ['/commandes', 'Commandes', ShoppingBag], ['/dons', 'Dons', HeartHandshake], ['/recettes', 'Recettes', ChefHat], ['/evenements', 'Événements', CalendarDays], ['/blog', 'Blog', Newspaper], ['/intelligence', 'Food Intelligence', Sparkles]],
  ASSOCIATION: [DASH, ['/dons', 'Besoins & dons', HeartHandshake], ['/offres', 'Offres', Apple], ['/evenements', 'Événements', CalendarDays], ['/recettes', 'Recettes', ChefHat], ['/blog', 'Blog', Newspaper], ['/intelligence', 'Food Intelligence', Sparkles]],
  ADMIN: [DASH, ['/offres', 'Offres', Apple], ['/commandes', 'Commandes', ShoppingBag], ['/dons', 'Dons', HeartHandshake], ['/evenements', 'Événements', CalendarDays], ['/blog', 'Articles', Newspaper], ['/recettes', 'Recettes', ChefHat], ['/intelligence', 'Food Intelligence', Sparkles]],
}

export function AppLayout() {
  const role = mainRole() || 'CITOYEN'
  const navigate = useNavigate()
  const [menu, setMenu] = useState(false)
  const { pathname } = useLocation()
  useEffect(() => { setMenu(false) }, [pathname])
  const chercher = (e) => { e.preventDefault(); navigate(`/offres?q=${encodeURIComponent(new FormData(e.currentTarget).get('q').trim())}`) }
  return (
    <div className="app">
      <a className="saut" href="#contenu">Aller au contenu</a>
      <aside className={menu ? 'side ouvert' : 'side'}>
        <Logo />
        <button className="icone burger" aria-label="Menu" aria-expanded={menu} onClick={() => setMenu(!menu)}>{menu ? <X /> : <Menu />}</button>
        <nav aria-label="Menu principal">{MENUS[role].map(([to, t, Icon]) => <NavLink key={to} to={to}><Icon size={18} aria-hidden="true" />{t}</NavLink>)}</nav>
      </aside>
      <div className="content">
        <div className="top">
          <form className="search" role="search" onSubmit={chercher}><Search size={16} aria-hidden="true" /><input name="q" aria-label="Rechercher une offre" placeholder="Rechercher une offre…" /></form>
          <span className="qui"><b>{profile().nom}</b><span className="muted">{ROLE_LABELS[role]}</span></span>
          <MenuProfil />
        </div>
        <Bandeau />
        <main className="wrap" id="contenu"><Outlet /></main>
      </div>
    </div>
  )
}

// Pages communes : menu latéral si connecté, en-tête public sinon
export const ShellLayout = () => (isLoggedIn() ? <AppLayout /> : <PublicLayout />)
