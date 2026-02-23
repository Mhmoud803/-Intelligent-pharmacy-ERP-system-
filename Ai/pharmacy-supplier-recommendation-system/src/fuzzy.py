import numpy as np


class TriangularFuzzyNumber:
    
    def __init__(self, lower: float, modal: float, upper: float):
        self.l = float(lower)
        self.m = float(modal)
        self.u = float(upper)
    
    def __repr__(self) -> str:
        return f"TFN({self.l:.3f}, {self.m:.3f}, {self.u:.3f})"
    
    def __add__(self, other: 'TriangularFuzzyNumber') -> 'TriangularFuzzyNumber':
        return TriangularFuzzyNumber(
            self.l + other.l,
            self.m + other.m,
            self.u + other.u
        )
    
    def __mul__(self, other) -> 'TriangularFuzzyNumber':
        if isinstance(other, (int, float)):
            if other >= 0:
                return TriangularFuzzyNumber(self.l * other, self.m * other, self.u * other)
            return TriangularFuzzyNumber(self.u * other, self.m * other, self.l * other)
        return TriangularFuzzyNumber(
            self.l * other.l,
            self.m * other.m,
            self.u * other.u
        )
    
    def __truediv__(self, scalar: float) -> 'TriangularFuzzyNumber':
        if scalar > 0:
            return TriangularFuzzyNumber(self.l / scalar, self.m / scalar, self.u / scalar)
        return TriangularFuzzyNumber(self.u / scalar, self.m / scalar, self.l / scalar)
    
    def defuzzify(self) -> float:
        return (self.l + 4 * self.m + self.u) / 6
    
    def distance_to(self, other: 'TriangularFuzzyNumber') -> float:
        return np.sqrt(
            ((self.l - other.l) ** 2 + (self.m - other.m) ** 2 + (self.u - other.u) ** 2) / 3
        )


TFN = TriangularFuzzyNumber


RATING_SCALE = {
    'VP': TFN(0.0, 0.0, 0.1),
    'P':  TFN(0.0, 0.1, 0.3),
    'MP': TFN(0.1, 0.3, 0.5),
    'F':  TFN(0.3, 0.5, 0.7),
    'MG': TFN(0.5, 0.7, 0.9),
    'G':  TFN(0.7, 0.9, 1.0),
    'VG': TFN(0.9, 1.0, 1.0),
}

IMPORTANCE_SCALE = {
    'VL': TFN(0.0, 0.0, 0.1),
    'L':  TFN(0.0, 0.1, 0.3),
    'ML': TFN(0.1, 0.3, 0.5),
    'M':  TFN(0.3, 0.5, 0.7),
    'MH': TFN(0.5, 0.7, 0.9),
    'H':  TFN(0.7, 0.9, 1.0),
    'VH': TFN(0.9, 1.0, 1.0),
}


def value_to_linguistic_rating(value: float) -> str:
    if value < 1.5:
        return 'VP'
    elif value < 3.0:
        return 'P'
    elif value < 4.5:
        return 'MP'
    elif value < 5.5:
        return 'F'
    elif value < 7.0:
        return 'MG'
    elif value < 8.5:
        return 'G'
    else:
        return 'VG'


def pca_score_to_importance(score: float) -> str:
    if score < 1.5:
        return 'VL'
    elif score < 3.0:
        return 'L'
    elif score < 4.5:
        return 'ML'
    elif score < 5.5:
        return 'M'
    elif score < 7.0:
        return 'MH'
    elif score < 8.5:
        return 'H'
    else:
        return 'VH'
