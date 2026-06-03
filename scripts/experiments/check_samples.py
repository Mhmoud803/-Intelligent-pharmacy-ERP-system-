import joblib
import os

model_path = 'ai/app/models/lead_time_model.pkl'
if os.path.exists(model_path):
    payload = joblib.load(model_path)
    print(f"Number of samples trained with: {payload.get('trained_samples_count')}")
    print(f"R2 score: {payload.get('metrics', {}).get('r2')}")
else:
    print("Model file not found.")
