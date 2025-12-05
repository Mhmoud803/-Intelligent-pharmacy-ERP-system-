import { Card } from "./ui/card";
import { LineChart, Line, PieChart, Pie, Cell, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer } from "recharts";

export function ChartsSection() {
  const purchaseTrendsData = [
    { month: "Jun", amount: 245 },
    { month: "Jul", amount: 285 },
    { month: "Aug", amount: 265 },
    { month: "Sep", amount: 310 },
    { month: "Oct", amount: 295 },
    { month: "Nov", amount: 328 },
  ];

  const supplierSpendData = [
    { name: "MediSupply Co", value: 35, color: "#06b6d4" },
    { name: "PharmaCare Inc", value: 28, color: "#3b82f6" },
    { name: "HealthFirst Ltd", value: 22, color: "#8b5cf6" },
    { name: "Global Pharma", value: 15, color: "#ec4899" },
  ];

  return (
    <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 mb-8">
      {/* Line Chart */}
      <Card className="p-6 shadow-sm">
        <h3 className="mb-6">Purchase Trends (Last 6 Months)</h3>
        <ResponsiveContainer width="100%" height={300}>
          <LineChart data={purchaseTrendsData}>
            <CartesianGrid strokeDasharray="3 3" stroke="#f0f0f0" />
            <XAxis 
              dataKey="month" 
              tick={{ fontSize: 12 }}
              stroke="#94a3b8"
            />
            <YAxis 
              tick={{ fontSize: 12 }}
              stroke="#94a3b8"
              label={{ value: 'Amount ($K)', angle: -90, position: 'insideLeft', style: { fontSize: 12 } }}
            />
            <Tooltip 
              contentStyle={{ 
                backgroundColor: 'white', 
                border: '1px solid #e2e8f0',
                borderRadius: '8px',
                fontSize: '14px'
              }}
              formatter={(value: number) => [`$${value}K`, 'Amount']}
            />
            <Line 
              type="monotone" 
              dataKey="amount" 
              stroke="#06b6d4" 
              strokeWidth={3}
              dot={{ fill: '#06b6d4', r: 5 }}
              activeDot={{ r: 7 }}
            />
          </LineChart>
        </ResponsiveContainer>
      </Card>

      {/* Pie Chart */}
      <Card className="p-6 shadow-sm">
        <h3 className="mb-6">Supplier Spend Distribution</h3>
        <ResponsiveContainer width="100%" height={300}>
          <PieChart>
            <Pie
              data={supplierSpendData}
              cx="50%"
              cy="50%"
              labelLine={false}
              label={({ name, value }) => `${value}%`}
              outerRadius={100}
              fill="#8884d8"
              dataKey="value"
            >
              {supplierSpendData.map((entry, index) => (
                <Cell key={`cell-${index}`} fill={entry.color} />
              ))}
            </Pie>
            <Tooltip 
              contentStyle={{ 
                backgroundColor: 'white', 
                border: '1px solid #e2e8f0',
                borderRadius: '8px',
                fontSize: '14px'
              }}
              formatter={(value: number) => [`${value}%`, 'Share']}
            />
            <Legend 
              verticalAlign="bottom" 
              height={36}
              iconType="circle"
              formatter={(value) => <span style={{ fontSize: '14px' }}>{value}</span>}
            />
          </PieChart>
        </ResponsiveContainer>
      </Card>
    </div>
  );
}
