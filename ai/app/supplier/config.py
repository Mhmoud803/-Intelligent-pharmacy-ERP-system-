N_SUPPLIERS = 20
N_PRODUCTS = 3
ORDER_HISTORY_DAYS = 365

LONG_WINDOW_DEALS = 20
SHORT_WINDOW_DEALS = 5

RANKING_CRITERIA = [
    'OnTimeRate',
    'FillRate',
    'QualityRate',
    'PriceScore',
    'OnTimeTrend',
    'QualityTrend',
]

BENEFIT_CRITERIA = ['OnTimeRate', 'FillRate', 'QualityRate', 'PriceScore', 'OnTimeTrend', 'QualityTrend']

COST_CRITERIA = []

PCA_VARIANCE_THRESHOLD = 0.85
N_CRITERIA_SELECT = 5

PRODUCT_DEMANDS = {
    'Product_A': 300,
    'Product_B': 400,
    'Product_C': 250,
}

MIN_SUPPLIERS = 1
MAX_SUPPLIERS = 4
MAX_SUPPLIERS_PER_PRODUCT = 1  # Maximum number of suppliers allowed per product
MIN_ORDER_QTY = 20

RFQ_PRICES = {
    ('Supplier_01', 'Product_A'): 14.20,
    ('Supplier_01', 'Product_B'): 11.30,
    ('Supplier_01', 'Product_C'): 9.10,
    ('Supplier_02', 'Product_A'): 12.80,
    ('Supplier_02', 'Product_B'): 10.50,
    ('Supplier_02', 'Product_C'): 8.40,
    ('Supplier_03', 'Product_A'): 13.50,
    ('Supplier_03', 'Product_B'): 9.80,
    ('Supplier_03', 'Product_C'): 8.90,
    ('Supplier_04', 'Product_A'): 12.40,
    ('Supplier_04', 'Product_B'): 11.10,
    ('Supplier_04', 'Product_C'): 7.80,
    ('Supplier_05', 'Product_A'): 14.00,
    ('Supplier_05', 'Product_B'): 10.20,
    ('Supplier_05', 'Product_C'): 9.30,
    ('Supplier_06', 'Product_A'): 13.10,
    ('Supplier_06', 'Product_B'): 10.80,
    ('Supplier_06', 'Product_C'): 8.20,
    ('Supplier_07', 'Product_A'): 12.90,
    ('Supplier_07', 'Product_B'): 11.40,
    ('Supplier_07', 'Product_C'): 8.60,
    ('Supplier_08', 'Product_A'): 13.70,
    ('Supplier_08', 'Product_B'): 9.90,
    ('Supplier_08', 'Product_C'): 9.00,
    ('Supplier_09', 'Product_A'): 14.50,
    ('Supplier_09', 'Product_B'): 10.60,
    ('Supplier_09', 'Product_C'): 7.90,
    ('Supplier_10', 'Product_A'): 12.60,
    ('Supplier_10', 'Product_B'): 11.20,
    ('Supplier_10', 'Product_C'): 8.70,
    ('Supplier_11', 'Product_A'): 13.30,
    ('Supplier_11', 'Product_B'): 10.00,
    ('Supplier_11', 'Product_C'): 9.20,
    ('Supplier_12', 'Product_A'): 14.10,
    ('Supplier_12', 'Product_B'): 10.70,
    ('Supplier_12', 'Product_C'): 8.30,
    ('Supplier_13', 'Product_A'): 12.70,
    ('Supplier_13', 'Product_B'): 11.50,
    ('Supplier_13', 'Product_C'): 8.50,
    ('Supplier_14', 'Product_A'): 13.80,
    ('Supplier_14', 'Product_B'): 9.70,
    ('Supplier_14', 'Product_C'): 9.40,
    ('Supplier_15', 'Product_A'): 13.00,
    ('Supplier_15', 'Product_B'): 10.40,
    ('Supplier_15', 'Product_C'): 8.00,
    ('Supplier_16', 'Product_A'): 14.30,
    ('Supplier_16', 'Product_B'): 11.00,
    ('Supplier_16', 'Product_C'): 8.80,
    ('Supplier_17', 'Product_A'): 12.50,
    ('Supplier_17', 'Product_B'): 10.30,
    ('Supplier_17', 'Product_C'): 9.50,
    ('Supplier_18', 'Product_A'): 13.40,
    ('Supplier_18', 'Product_B'): 9.60,
    ('Supplier_18', 'Product_C'): 8.10,
    ('Supplier_19', 'Product_A'): 13.90,
    ('Supplier_19', 'Product_B'): 11.60,
    ('Supplier_19', 'Product_C'): 7.70,
    ('Supplier_20', 'Product_A'): 12.30,
    ('Supplier_20', 'Product_B'): 10.90,
    ('Supplier_20', 'Product_C'): 9.60,
}