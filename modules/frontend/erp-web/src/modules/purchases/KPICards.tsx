import { DollarSign, Package, Users, AlertTriangle, ArrowRight } from "lucide-react";
import { Card } from "./ui/card";
import { Button } from "./ui/button";

export function KPICards() {
  const kpis = [
    {
      title: "Total Purchases",
      value: "$328K",
      subtitle: "Total Purchases This Month",
      icon: DollarSign,
      iconBg: "bg-blue-100",
      iconColor: "text-blue-600",
      cardBg: "bg-gradient-to-br from-blue-50 to-white",
    },
    {
      title: "Pending Orders",
      value: "12",
      subtitle: "Awaiting Approval",
      icon: Package,
      iconBg: "bg-teal-100",
      iconColor: "text-teal-600",
      cardBg: "bg-gradient-to-br from-teal-50 to-white",
    },
    {
      title: "Active Suppliers",
      value: "47",
      subtitle: "Currently Supplying",
      icon: Users,
      iconBg: "bg-green-100",
      iconColor: "text-green-600",
      cardBg: "bg-gradient-to-br from-green-50 to-white",
    },
    {
      title: "Delayed Orders",
      value: "03",
      subtitle: "Requires Attention",
      icon: AlertTriangle,
      iconBg: "bg-red-100",
      iconColor: "text-red-600",
      cardBg: "bg-gradient-to-br from-red-50 to-white",
    },
  ];

  return (
    <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6 mb-8">
      {kpis.map((kpi) => {
        const Icon = kpi.icon;
        return (
          <Card
            key={kpi.title}
            className={`${kpi.cardBg} border-0 shadow-sm hover:shadow-md transition-shadow`}
          >
            <div className="p-6">
              <div className="flex items-start justify-between mb-4">
                <div className={`${kpi.iconBg} ${kpi.iconColor} p-3 rounded-xl`}>
                  <Icon className="w-6 h-6" />
                </div>
              </div>
              
              <div className="mb-4">
                <h3 className="text-3xl mb-1">{kpi.value}</h3>
                <p className="text-gray-600">{kpi.subtitle}</p>
              </div>

              <Button variant="ghost" size="sm" className="gap-2 p-0 h-auto hover:bg-transparent text-gray-600 hover:text-gray-900">
                <span>View Details</span>
                <ArrowRight className="w-4 h-4" />
              </Button>
            </div>
          </Card>
        );
      })}
    </div>
  );
}
