import { ArrowRight, Sparkles, TrendingDown, Clock, Star } from "lucide-react";
import { Card } from "./ui/card";
import { Badge } from "./ui/badge";

export function AIComparisonWidget() {
  const comparisons = [
    {
      vendor: "MediSupply Co",
      price: "$11.20",
      leadTime: "7 days",
      rating: 4.8,
      isSuggested: true,
    },
    {
      vendor: "PharmaCare Inc",
      price: "$12.45",
      leadTime: "5 days",
      rating: 4.5,
      isSuggested: false,
    },
    {
      vendor: "HealthFirst Ltd",
      price: "$11.80",
      leadTime: "10 days",
      rating: 4.6,
      isSuggested: false,
    },
  ];

  return (
    <Card className="p-6 shadow-sm mb-8 border-2 border-purple-200 bg-gradient-to-br from-purple-50 to-white">
      <div className="flex items-center gap-2 mb-6">
        <div className="p-2 bg-purple-100 rounded-lg">
          <Sparkles className="w-5 h-5 text-purple-600" />
        </div>
        <h3>AI Quotation Comparison</h3>
        <Badge className="bg-purple-100 text-purple-700 hover:bg-purple-100 ml-2">
          AI Powered
        </Badge>
      </div>

      <div className="overflow-x-auto">
        <table className="w-full">
          <thead>
            <tr className="border-b border-gray-200">
              <th className="text-left py-3 px-4">Vendor</th>
              <th className="text-left py-3 px-4">Price (per unit)</th>
              <th className="text-left py-3 px-4">Lead Time</th>
              <th className="text-left py-3 px-4">Delivery Rating</th>
              <th className="text-left py-3 px-4">Recommendation</th>
            </tr>
          </thead>
          <tbody>
            {comparisons.map((comp) => (
              <tr
                key={comp.vendor}
                className={`border-b border-gray-100 ${
                  comp.isSuggested ? "bg-green-50" : ""
                }`}
              >
                <td className="py-4 px-4">{comp.vendor}</td>
                <td className="py-4 px-4">
                  <div className="flex items-center gap-2">
                    <span>{comp.price}</span>
                    {comp.isSuggested && (
                      <TrendingDown className="w-4 h-4 text-green-600" />
                    )}
                  </div>
                </td>
                <td className="py-4 px-4">
                  <div className="flex items-center gap-2">
                    <Clock className="w-4 h-4 text-gray-400" />
                    <span>{comp.leadTime}</span>
                  </div>
                </td>
                <td className="py-4 px-4">
                  <div className="flex items-center gap-1">
                    <Star className="w-4 h-4 fill-yellow-400 text-yellow-400" />
                    <span>{comp.rating}</span>
                  </div>
                </td>
                <td className="py-4 px-4">
                  {comp.isSuggested ? (
                    <Badge className="bg-green-500 text-white hover:bg-green-500">
                      Suggested Supplier
                    </Badge>
                  ) : (
                    <span className="text-gray-400">—</span>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div className="flex justify-end pt-4 border-t border-gray-200 mt-4">
        <button className="flex items-center gap-2 text-purple-600 hover:text-purple-700 transition-colors">
          <span>View Full Comparison</span>
          <ArrowRight className="w-4 h-4" />
        </button>
      </div>
    </Card>
  );
}
