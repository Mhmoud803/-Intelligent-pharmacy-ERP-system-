import { Card } from "./ui/card";
import { Badge } from "./ui/badge";
import { Sparkles } from "lucide-react";
import {
  LineChart,
  Line,
  BarChart,
  Bar,
  PieChart,
  Pie,
  Cell,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Legend,
  ResponsiveContainer,
} from "recharts";

export function AnalyticsCharts() {
  // Spend Over Time Data
  const spendData = [
    { month: "May", spend: 38500, forecast: 39000 },
    { month: "Jun", spend: 42300, forecast: 42000 },
    { month: "Jul", spend: 45800, forecast: 45500 },
    { month: "Aug", spend: 48200, forecast: 48000 },
    { month: "Sep", spend: 51600, forecast: 52000 },
    { month: "Oct", spend: 54300, forecast: 54500 },
    { month: "Nov", spend: 58700, forecast: 58000 },
  ];

  // Supplier Performance Data
  const supplierPerformanceData = [
    { supplier: "HealthFirst", score: 95 },
    { supplier: "MediSupply", score: 92 },
    { supplier: "PharmaLink", score: 90 },
    { supplier: "PharmaCare", score: 88 },
    { supplier: "Global Pharma", score: 85 },
    { supplier: "MedCare", score: 78 },
  ];

  // Expiry Rejection Data
  const expiryRejectionData = [
    { name: "Accepted", value: 92.5, color: "#10b981" },
    { name: "Expired on Arrival", value: 2.8, color: "#ef4444" },
    { name: "Near Expiry (<6mo)", value: 3.2, color: "#f59e0b" },
    { name: "Other Quality Issues", value: 1.5, color: "#6b7280" },
  ];

  // Purchase Forecast Data (AI-based)
  const forecastData = [
    { month: "Nov", actual: 58700, predicted: 58000, aiLower: 56000, aiUpper: 60000 },
    { month: "Dec", actual: null, predicted: 62500, aiLower: 60000, aiUpper: 65000 },
    { month: "Jan", actual: null, predicted: 65800, aiLower: 63000, aiUpper: 68500 },
    { month: "Feb", actual: null, predicted: 68200, aiLower: 65500, aiUpper: 71000 },
    { month: "Mar", actual: null, predicted: 71500, aiLower: 68500, aiUpper: 74500 },
    { month: "Apr", actual: null, predicted: 74300, aiLower: 71000, aiUpper: 77500 },
  ];

  return (
    <div className="space-y-6">
      {/* Row 1: Spend Over Time */}
      <Card className="p-6 shadow-sm">
        <h3 className="mb-6">Spend Over Time</h3>
        <ResponsiveContainer width="100%" height={300}>
          <LineChart data={spendData}>
            <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
            <XAxis 
              dataKey="month" 
              stroke="#6b7280"
              style={{ fontSize: "14px" }}
            />
            <YAxis 
              stroke="#6b7280"
              style={{ fontSize: "14px" }}
              tickFormatter={(value) => `$${(value / 1000).toFixed(0)}k`}
            />
            <Tooltip 
              contentStyle={{
                backgroundColor: "#fff",
                border: "1px solid #e5e7eb",
                borderRadius: "8px",
                fontSize: "14px",
              }}
              formatter={(value: number) => `$${value.toLocaleString()}`}
            />
            <Legend 
              wrapperStyle={{ fontSize: "14px" }}
              iconType="line"
            />
            <Line 
              type="monotone" 
              dataKey="spend" 
              stroke="#06b6d4" 
              strokeWidth={3}
              name="Actual Spend"
              dot={{ fill: "#06b6d4", r: 5 }}
              activeDot={{ r: 7 }}
            />
            <Line 
              type="monotone" 
              dataKey="forecast" 
              stroke="#8b5cf6" 
              strokeWidth={2}
              strokeDasharray="5 5"
              name="Forecast"
              dot={{ fill: "#8b5cf6", r: 4 }}
            />
          </LineChart>
        </ResponsiveContainer>
      </Card>

      {/* Row 2: Supplier Performance & Expiry Rejection */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Supplier Performance */}
        <Card className="p-6 shadow-sm">
          <h3 className="mb-6">Supplier Performance Comparison</h3>
          <ResponsiveContainer width="100%" height={300}>
            <BarChart data={supplierPerformanceData} layout="vertical">
              <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
              <XAxis 
                type="number" 
                domain={[0, 100]}
                stroke="#6b7280"
                style={{ fontSize: "14px" }}
              />
              <YAxis 
                type="category"
                dataKey="supplier" 
                stroke="#6b7280"
                style={{ fontSize: "14px" }}
                width={100}
              />
              <Tooltip 
                contentStyle={{
                  backgroundColor: "#fff",
                  border: "1px solid #e5e7eb",
                  borderRadius: "8px",
                  fontSize: "14px",
                }}
                formatter={(value: number) => `${value}%`}
              />
              <Bar dataKey="score" radius={[0, 8, 8, 0]}>
                {supplierPerformanceData.map((entry, index) => (
                  <Cell 
                    key={`cell-${index}`}
                    fill={
                      entry.score >= 90 
                        ? "#10b981" 
                        : entry.score >= 80 
                        ? "#06b6d4" 
                        : entry.score >= 70
                        ? "#f59e0b"
                        : "#ef4444"
                    }
                  />
                ))}
              </Bar>
            </BarChart>
          </ResponsiveContainer>
        </Card>

        {/* Expiry Rejection Rate */}
        <Card className="p-6 shadow-sm">
          <h3 className="mb-6">Expiry & Rejection Rate</h3>
          <div className="flex items-center justify-between">
            <ResponsiveContainer width="60%" height={300}>
              <PieChart>
                <Pie
                  data={expiryRejectionData}
                  cx="50%"
                  cy="50%"
                  innerRadius={60}
                  outerRadius={100}
                  paddingAngle={2}
                  dataKey="value"
                >
                  {expiryRejectionData.map((entry, index) => (
                    <Cell key={`cell-${index}`} fill={entry.color} />
                  ))}
                </Pie>
                <Tooltip 
                  contentStyle={{
                    backgroundColor: "#fff",
                    border: "1px solid #e5e7eb",
                    borderRadius: "8px",
                    fontSize: "14px",
                  }}
                  formatter={(value: number) => `${value.toFixed(1)}%`}
                />
              </PieChart>
            </ResponsiveContainer>
            
            {/* Legend */}
            <div className="space-y-3 flex-1">
              {expiryRejectionData.map((item, index) => (
                <div key={index} className="flex items-center justify-between">
                  <div className="flex items-center gap-2">
                    <div 
                      className="w-3 h-3 rounded-full" 
                      style={{ backgroundColor: item.color }}
                    />
                    <span className="text-sm text-gray-700">{item.name}</span>
                  </div>
                  <span className="text-sm">{item.value}%</span>
                </div>
              ))}
            </div>
          </div>
        </Card>
      </div>

      {/* Row 3: Purchase Forecast (AI-based) */}
      <Card className="p-6 shadow-sm">
        <div className="flex items-center justify-between mb-6">
          <h3>Purchase Forecast (AI Prediction)</h3>
          <Badge className="bg-purple-100 text-purple-700 hover:bg-purple-100 gap-2">
            <Sparkles className="w-4 h-4" />
            AI-Powered
          </Badge>
        </div>
        <p className="text-sm text-gray-600 mb-6">
          Machine learning model predicts future purchase requirements based on historical trends, seasonality, and consumption patterns.
        </p>
        <ResponsiveContainer width="100%" height={300}>
          <LineChart data={forecastData}>
            <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
            <XAxis 
              dataKey="month" 
              stroke="#6b7280"
              style={{ fontSize: "14px" }}
            />
            <YAxis 
              stroke="#6b7280"
              style={{ fontSize: "14px" }}
              tickFormatter={(value) => `$${(value / 1000).toFixed(0)}k`}
            />
            <Tooltip 
              contentStyle={{
                backgroundColor: "#fff",
                border: "1px solid #e5e7eb",
                borderRadius: "8px",
                fontSize: "14px",
              }}
              formatter={(value: number) => value ? `$${value.toLocaleString()}` : "N/A"}
            />
            <Legend 
              wrapperStyle={{ fontSize: "14px" }}
              iconType="line"
            />
            
            {/* Prediction Range (shaded area) */}
            <Line 
              type="monotone" 
              dataKey="aiUpper" 
              stroke="#e9d5ff" 
              strokeWidth={1}
              dot={false}
              name="Upper Bound"
              strokeDasharray="3 3"
            />
            <Line 
              type="monotone" 
              dataKey="aiLower" 
              stroke="#e9d5ff" 
              strokeWidth={1}
              dot={false}
              name="Lower Bound"
              strokeDasharray="3 3"
            />
            
            {/* Actual Data */}
            <Line 
              type="monotone" 
              dataKey="actual" 
              stroke="#06b6d4" 
              strokeWidth={3}
              name="Actual"
              dot={{ fill: "#06b6d4", r: 5 }}
              activeDot={{ r: 7 }}
            />
            
            {/* AI Prediction */}
            <Line 
              type="monotone" 
              dataKey="predicted" 
              stroke="#8b5cf6" 
              strokeWidth={3}
              name="AI Prediction"
              dot={{ fill: "#8b5cf6", r: 5 }}
              activeDot={{ r: 7 }}
            />
          </LineChart>
        </ResponsiveContainer>
      </Card>
    </div>
  );
}
