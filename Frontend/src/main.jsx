import React from 'react'
import ReactDOM from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import App from './App.jsx'
import { initAuth } from './auth.js'
import './styles.css'

// On initialise Keycloak avant d'afficher l'application (si Keycloak est arrêté, les pages publiques restent affichées)
initAuth()
  .catch((e) => console.error('Keycloak indisponible', e))
  .finally(() => {
    ReactDOM.createRoot(document.getElementById('root')).render(<BrowserRouter><App /></BrowserRouter>)
  })
