#!/usr/bin/env python3
import os
import sys
import unittest
from unittest.mock import patch

# Ensure the AI app directory is in Python's search path
sys.path.append(os.path.join(os.path.dirname(os.path.dirname(__file__)), "ai"))

from app.supplier.lead_time_predictor import LeadTimePredictor
from app.supplier.db_loader import count_real_orders

class TestThresholdBootstrap(unittest.TestCase):

    def setUp(self):
        # Reset predictor singleton state before each test
        LeadTimePredictor._model_pipeline = None
        LeadTimePredictor._trained_suppliers = set()
        LeadTimePredictor._trained_products = set()
        self.predictor = LeadTimePredictor()

    @patch("app.supplier.lead_time_predictor.count_real_orders")
    def test_bootstrap_mode_active_when_low_data(self, mock_count):
        # 1. Mock count to return 10 (less than 50 threshold)
        mock_count.return_value = 10
        print(f"\n--- Running test: bootstrap_mode_active_when_low_data ---")
        print(f"Mocked count_real_orders() to return: {mock_count.return_value}")

        # 2. Verify train_model returns awaiting_data status
        train_result = self.predictor.train_model()
        print(f"train_model() output: {train_result}")
        self.assertEqual(train_result["status"], "awaiting_data")
        self.assertEqual(train_result["currentOrders"], 10)
        self.assertEqual(train_result["requiredOrders"], 50)

        # 3. Verify predict_lead_time bypasses ML and returns 4.0 default
        pred_days, is_cold_start = self.predictor.predict_lead_time(
            supplier_id="101",
            product_id="a3e45678-e89b-12d3-a456-426614174000",
            quantity=100,
            order_date_str="2026-06-02"
        )
        print(f"predict_lead_time() output: {pred_days} days, isColdStart={is_cold_start}")
        self.assertEqual(pred_days, 4.0)
        self.assertTrue(is_cold_start)

    @patch("app.supplier.lead_time_predictor.count_real_orders")
    def test_active_mode_when_enough_data(self, mock_count):
        # 1. Mock count to return 2400 (exceeds 50 threshold)
        mock_count.return_value = 2400
        print(f"\n--- Running test: active_mode_when_enough_data ---")
        print(f"Mocked count_real_orders() to return: {mock_count.return_value}")

        # 2. Verify train_model triggers actual ML training and returns success
        train_result = self.predictor.train_model()
        print(f"train_model() output: {train_result}")
        self.assertEqual(train_result["status"], "success")
        self.assertIn("metrics", train_result)
        
        # 3. Verify predict_lead_time runs RF inference and returns dynamic prediction
        # Select a supplier and product from the trained sets to avoid cold start
        trained_supplier = list(self.predictor._trained_suppliers)[0]
        trained_product = list(self.predictor._trained_products)[0]
        print(f"Predicting for trained supplier: {trained_supplier}, product: {trained_product}")
        pred_days, is_cold_start = self.predictor.predict_lead_time(
            supplier_id=trained_supplier,
            product_id=trained_product,
            quantity=100,
            order_date_str="2026-06-02"
        )
        print(f"predict_lead_time() output: {pred_days} days, isColdStart={is_cold_start}")
        self.assertGreaterEqual(pred_days, 1.0)
        self.assertFalse(is_cold_start)

if __name__ == "__main__":
    unittest.main()
