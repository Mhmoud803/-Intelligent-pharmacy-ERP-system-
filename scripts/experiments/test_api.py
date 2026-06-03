from app.supplier.lead_time_predictor import LeadTimePredictor
import logging

logging.basicConfig(level=logging.INFO)

predictor = LeadTimePredictor()
days, cold_start = predictor.predict_lead_time("123", "a319c827-118c-45ce-aec3-905cc0bf63ce", 500, "2026-06-05")
print(f"Predicted days: {days}, Cold Start: {cold_start}")
