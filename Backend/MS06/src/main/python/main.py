from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from typing import List, Optional
from datetime import date, datetime
import numpy as np
from sklearn.linear_model import LinearRegression
from sklearn.preprocessing import StandardScaler
import pandas as pd

app = FastAPI(title="ReFood ML Service", version="1.0.0")

# Modèle ML simplifié pour MVP
class SurplusModel:
    def __init__(self):
        self.model = LinearRegression()
        self.scaler = StandardScaler()
        self.is_trained = False
        self._train_mock_model()

    def _train_mock_model(self):
        # Entraînement sur données fictives pour MVP
        X = np.array([
            [1, 10, 5],   # merchant_id_hash, historique_offres, quantite_moyenne
            [2, 15, 8],
            [1, 12, 6],
            [3, 20, 10],
            [2, 18, 9],
            [1, 8, 4],
            [3, 25, 12],
            [2, 14, 7],
        ])
        y = np.array([3, 5, 4, 8, 7, 2, 10, 5])  # surplus prédit

        X_scaled = self.scaler.fit_transform(X)
        self.model.fit(X_scaled, y)
        self.is_trained = True

    def predict(self, merchant_id: int, historique_offres: int, quantite_moyenne: int) -> float:
        if not self.is_trained:
            self._train_mock_model()

        merchant_hash = hash(str(merchant_id)) % 100
        X = np.array([[merchant_hash, historique_offres, quantite_moyenne]])
        X_scaled = self.scaler.transform(X)
        prediction = self.model.predict(X_scaled)[0]
        return max(0, int(prediction))

ml_model = SurplusModel()

# DTOs
class SurplusRequest(BaseModel):
    merchant_id: str
    category: str
    historique_offres: int = 0
    quantite_moyenne: int = 5

class SurplusResponse(BaseModel):
    merchant_id: str
    category: str
    expected_qty: int
    confidence: float
    for_date: date
    generated_at: datetime

class RecommendationRequest(BaseModel):
    offer_category: str
    merchant_id: Optional[str] = None

class RecommendationResponse(BaseModel):
    association_id: str
    offer_category: str
    score: float

# Associations fictives
ASSOCIATIONS = [
    {"id": "assoc-001", "categories": ["Fruits et légumes", "Boulangerie"], "location": "Tunis"},
    {"id": "assoc-002", "categories": ["Produits laitiers", "Boulangerie"], "location": "Ariana"},
    {"id": "assoc-003", "categories": ["Fruits et légumes", "Viande"], "location": "Sfax"},
    {"id": "assoc-004", "categories": ["Produits laitiers"], "location": "Bizerte"},
    {"id": "assoc-005", "categories": ["Viande", "Boulangerie"], "location": "Gabès"},
]

@app.get("/health")
def health():
    return {"status": "healthy", "model_trained": ml_model.is_trained}

@app.post("/predict/surplus", response_model=SurplusResponse)
def predict_surplus(request: SurplusRequest):
    """
    Prédit le surplus pour un commerçant et une catégorie.
    Utilise un modèle de régression linéaire (scikit-learn).
    """
    try:
        predicted_qty = ml_model.predict(
            int(hash(request.merchant_id)),
            request.historique_offres,
            request.quantite_moyenne
        )

        # Confidence basée sur le volume d'historique
        confidence = min(0.95, 0.5 + (request.historique_offres * 0.02))

        return SurplusResponse(
            merchant_id=request.merchant_id,
            category=request.category,
            expected_qty=predicted_qty,
            confidence=round(confidence, 2),
            for_date=date.today(),
            generated_at=datetime.now()
        )
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))

@app.post("/recommend/associations", response_model=List[RecommendationResponse])
def recommend_associations(request: RecommendationRequest):
    """
    Recommande des associations compatibles pour une catégorie d'offre.
    Score basé sur la correspondance de catégorie et un facteur aléatoire pour diversité.
    """
    try:
        recommendations = []
        for assoc in ASSOCIATIONS:
            if request.offer_category in assoc["categories"]:
                # Score : base 0.7 + aléatoire 0.0-0.25
                score = 0.7 + (np.random.random() * 0.25)
                recommendations.append(RecommendationResponse(
                    association_id=assoc["id"],
                    offer_category=request.offer_category,
                    score=round(score, 2)
                ))

        # Trier par score décroissant
        recommendations.sort(key=lambda x: x.score, reverse=True)
        return recommendations[:3]  # Top 3
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))

if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=8001)
