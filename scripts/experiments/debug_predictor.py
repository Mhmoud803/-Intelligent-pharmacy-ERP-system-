from app.supplier.lead_time_predictor import LeadTimePredictor
import logging
import psycopg2

logging.basicConfig(level=logging.INFO)

DB_CONFIG = {
    "host": "localhost",
    "port": 5433,
    "dbname": "pharmacy_db",
    "user": "admin",
    "password": "supersecretpassword",
}

conn = psycopg2.connect(**DB_CONFIG)
cursor = conn.cursor()
cursor.execute("SELECT supplier_id FROM supplier LIMIT 1")
sup_id = str(cursor.fetchone()[0])
cursor.execute("SELECT product_id FROM products LIMIT 1")
prod_id = str(cursor.fetchone()[0])
conn.close()

predictor = LeadTimePredictor()
days = predictor.predict_lead_time(sup_id, prod_id, 300, "2026-04-10")
print(f"Predicted days: {days}")
