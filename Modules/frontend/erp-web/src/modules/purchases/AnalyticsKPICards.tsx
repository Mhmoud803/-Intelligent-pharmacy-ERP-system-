import { DollarSign, Clock, Award, TrendingUp } from "lucide-react";
import { Card } from "./ui/card";

export function AnalyticsKPICards() {
  const kpis = [
    {
      title: "Total Spend",
      value: "$456,780",
      change: "+12.5%",
      changeType: "increase",
      icon: DollarSign,
      gradient: "from-green-500 to-emerald-600",
      period: "Last 30 days",
    },
    {
      title: "Avg Lead Time",
      value: "6.2 days",
      change: "-0.8 days",
      changeType: "decrease",
      icon: Clock,
      gradient: "from-blue-500 to-cyan-600",
      period: "Across all suppliers",
    },
    {
      title: "Top Supplier",
      value: "HealthFirst Ltd",
      change: "95% score",
      changeType: "neutral",
      icon: Award,
      gradient: "from-purple-500 to-indigo-600",
      period: "Best performance",
    },
    {
      title: "Forecast Accuracy",
      value: "89.3%",
      change: "+4.2%",
      changeType: "increase",
      icon: TrendingUp,
      gradient: "from-orange-500 to-amber-600",
      period: "AI prediction accuracy",
    },
  ];

  return (
    <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6 mb-8">
      {kpis.map((kpi) => {
        const Icon = kpi.icon;
        return (
          <Card key={kpi.title} className="overflow-hidden">
            <div className={`h-2 bg-gradient-to-r ${kpi.gradient}`} />
            <div className="p-6">
              <div className="flex items-center justify-between mb-4">
                <div className={`p-3 rounded-lg bg-gradient-to-br ${kpi.gradient} bg-opacity-10`}>
                  <Icon className="w-6 h-6 text-white" style={{ filter: "drop-shadow(0 0 8px rgba(255,255,255,0.5))" }} />
                </div>
                <div className={`px-2 py-1 rounded-full text-xs ${
                  kpi.changeType === "increase" 
                    ? "bg-green-100 text-green-700" 
                    : kpi.changeType === "decrease" 
                    ? "bg-blue-100 text-blue-700"
                    : "bg-gray-100 text-gray-700"
                }`}>
                  {kpi.change}
                </div>
              </div>
              <h3 className="text-gray-600 mb-1">{kpi.title}</h3>
              <p className="text-3xl text-gray-900 mb-1">{kpi.value}</p>
              <p className="text-xs text-gray-500">{kpi.period}</p>
            </div>
          </Card>
        );
      })}
    </div>
  );
}
