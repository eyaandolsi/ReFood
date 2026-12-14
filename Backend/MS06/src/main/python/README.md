# Service Python ML pour MS06

Ce dossier contient le service Python FastAPI pour les prédictions ML de surplus.

## Installation

```bash
pip install -r requirements.txt
```

## Démarrage manuel

```bash
python main.py
```

Le service démarre sur `http://localhost:8001`

## Intégration avec MS06 Java

MS06 lance automatiquement ce service Python au démarrage via `PythonService.java`.
