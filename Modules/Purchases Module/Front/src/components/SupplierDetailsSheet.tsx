import { Mail, Phone, MapPin, TrendingUp, TrendingDown, Package, Edit, Star } from "lucide-react";
import {
  Sheet,
  SheetContent,
  SheetDescription,
  SheetHeader,
  SheetTitle,
} from "./ui/sheet";
import { Badge } from "./ui/badge";
import { Button } from "./ui/button";
import { Separator } from "./ui/separator";
import { Progress } from "./ui/progress";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "./ui/table";
import { Card } from "./ui/card";
import { LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from "recharts";

interface Supplier {
  id: string;
  name: string;
  contact: string;
  email: string;
  phone: string;
  address: string;
  avgLeadTime: string;
  performanceScore: number;
  status: string;
  statusColor: string;
  onTimeDelivery: number;
  rejectionRate: number;
  totalOrders: number;
  activeOrders: number;
  suppliedItems: {
    product: string;
    category: string;
    lastOrderDate: string;
    avgPrice: string;
  }[];
  performanceHistory: {
    month: string;
    score: number;
  }[];
}

interface SupplierDetailsSheetProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  supplier: Supplier | null;
}

export function SupplierDetailsSheet({ open, onOpenChange, supplier }: SupplierDetailsSheetProps) {
  if (!supplier) return null;

  const getScoreColor = (score: number) => {
    if (score >= 90) return "text-green-600";
    if (score >= 80) return "text-blue-600";
    if (score >= 70) return "text-yellow-600";
    return "text-red-600";
  };

  const getProgressColor = (score: number) => {
    if (score >= 90) return "bg-green-600";
    if (score >= 80) return "bg-blue-600";
    if (score >= 70) return "bg-yellow-600";
    return "bg-red-600";
  };

  return (
    <Sheet open={open} onOpenChange={onOpenChange}>
      <SheetContent className="w-full sm:max-w-2xl overflow-y-auto">
        <SheetHeader>
          <SheetTitle className="flex items-center justify-between">
            <span>Supplier Profile</span>
            <div className="flex items-center gap-2">
              <Badge className={supplier.statusColor}>
                {supplier.status}
              </Badge>
              <Button variant="outline" size="sm" className="gap-2">
                <Edit className="w-4 h-4" />
                Edit
              </Button>
            </div>
          </SheetTitle>
          <SheetDescription>
            {supplier.name} • {supplier.id}
          </SheetDescription>
        </SheetHeader>

        <div className="mt-6 space-y-6">
          {/* Contact Information */}
          <div>
            <h3 className="mb-4">Contact Information</h3>
            <div className="space-y-3 p-4 bg-gray-50 rounded-lg">
              <div className="flex items-center gap-3">
                <Mail className="w-5 h-5 text-gray-600" />
                <div>
                  <p className="text-sm text-gray-600">Email</p>
                  <p>{supplier.email}</p>
                </div>
              </div>
              <div className="flex items-center gap-3">
                <Phone className="w-5 h-5 text-gray-600" />
                <div>
                  <p className="text-sm text-gray-600">Phone</p>
                  <p>{supplier.phone}</p>
                </div>
              </div>
              <div className="flex items-center gap-3">
                <MapPin className="w-5 h-5 text-gray-600" />
                <div>
                  <p className="text-sm text-gray-600">Address</p>
                  <p>{supplier.address}</p>
                </div>
              </div>
            </div>
          </div>

          <Separator />

          {/* KPIs */}
          <div>
            <h3 className="mb-4">Performance KPIs</h3>
            
            {/* Performance Score */}
            <Card className="p-4 mb-4 bg-gradient-to-br from-cyan-50 to-blue-50 border-cyan-200">
              <div className="flex items-center justify-between mb-3">
                <div className="flex items-center gap-2">
                  <Star className="w-5 h-5 text-cyan-600" />
                  <p className="text-sm text-gray-700">Overall Performance Score</p>
                </div>
                <span className={`text-2xl ${getScoreColor(supplier.performanceScore)}`}>
                  {supplier.performanceScore}%
                </span>
              </div>
              <Progress 
                value={supplier.performanceScore} 
                className="h-2"
                style={{
                  background: "rgba(0,0,0,0.1)",
                }}
              />
            </Card>

            {/* Other KPIs */}
            <div className="grid grid-cols-2 gap-4">
              <Card className="p-4">
                <div className="flex items-center justify-between mb-2">
                  <p className="text-sm text-gray-600">On-Time Delivery</p>
                  {supplier.onTimeDelivery >= 90 ? (
                    <TrendingUp className="w-4 h-4 text-green-600" />
                  ) : (
                    <TrendingDown className="w-4 h-4 text-red-600" />
                  )}
                </div>
                <p className={`text-2xl ${getScoreColor(supplier.onTimeDelivery)}`}>
                  {supplier.onTimeDelivery}%
                </p>
                <div className="mt-2">
                  <div 
                    className={`h-1.5 rounded-full ${getProgressColor(supplier.onTimeDelivery)}`}
                    style={{ width: `${supplier.onTimeDelivery}%` }}
                  />
                </div>
              </Card>

              <Card className="p-4">
                <div className="flex items-center justify-between mb-2">
                  <p className="text-sm text-gray-600">Rejection Rate</p>
                  {supplier.rejectionRate <= 3 ? (
                    <TrendingUp className="w-4 h-4 text-green-600" />
                  ) : (
                    <TrendingDown className="w-4 h-4 text-red-600" />
                  )}
                </div>
                <p className={`text-2xl ${
                  supplier.rejectionRate <= 3 
                    ? "text-green-600" 
                    : supplier.rejectionRate <= 5 
                    ? "text-yellow-600" 
                    : "text-red-600"
                }`}>
                  {supplier.rejectionRate}%
                </p>
                <div className="mt-2">
                  <div 
                    className={supplier.rejectionRate <= 3 ? "bg-green-600" : supplier.rejectionRate <= 5 ? "bg-yellow-600" : "bg-red-600"}
                    style={{ width: `${Math.min(supplier.rejectionRate * 10, 100)}%`, height: "6px", borderRadius: "9999px" }}
                  />
                </div>
              </Card>

              <Card className="p-4">
                <p className="text-sm text-gray-600 mb-2">Total Orders</p>
                <p className="text-2xl text-gray-800">{supplier.totalOrders}</p>
              </Card>

              <Card className="p-4">
                <p className="text-sm text-gray-600 mb-2">Active Orders</p>
                <p className="text-2xl text-cyan-600">{supplier.activeOrders}</p>
              </Card>

              <Card className="p-4 col-span-2">
                <p className="text-sm text-gray-600 mb-2">Average Lead Time</p>
                <p className="text-2xl text-gray-800">{supplier.avgLeadTime}</p>
              </Card>
            </div>
          </div>

          <Separator />

          {/* Performance Chart */}
          <div>
            <h3 className="mb-4">Performance Trend (Last 6 Months)</h3>
            <Card className="p-4">
              <ResponsiveContainer width="100%" height={200}>
                <LineChart data={supplier.performanceHistory}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
                  <XAxis 
                    dataKey="month" 
                    stroke="#6b7280"
                    style={{ fontSize: "12px" }}
                  />
                  <YAxis 
                    stroke="#6b7280"
                    style={{ fontSize: "12px" }}
                    domain={[0, 100]}
                  />
                  <Tooltip 
                    contentStyle={{
                      backgroundColor: "#fff",
                      border: "1px solid #e5e7eb",
                      borderRadius: "8px",
                      fontSize: "12px",
                    }}
                  />
                  <Line 
                    type="monotone" 
                    dataKey="score" 
                    stroke="#06b6d4" 
                    strokeWidth={3}
                    dot={{ fill: "#06b6d4", r: 4 }}
                    activeDot={{ r: 6 }}
                  />
                </LineChart>
              </ResponsiveContainer>
            </Card>
          </div>

          <Separator />

          {/* Supplied Items */}
          <div>
            <div className="flex items-center gap-2 mb-4">
              <Package className="w-5 h-5 text-gray-600" />
              <h3>Supplied Items</h3>
            </div>
            <div className="border border-gray-200 rounded-lg overflow-hidden">
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Product</TableHead>
                    <TableHead>Category</TableHead>
                    <TableHead>Last Order</TableHead>
                    <TableHead className="text-right">Avg Price</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {supplier.suppliedItems.map((item, index) => (
                    <TableRow key={index}>
                      <TableCell>{item.product}</TableCell>
                      <TableCell className="text-gray-600">{item.category}</TableCell>
                      <TableCell className="text-gray-600">{item.lastOrderDate}</TableCell>
                      <TableCell className="text-right text-cyan-600">{item.avgPrice}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </div>
          </div>

          <Separator />

          {/* Action Buttons */}
          <div className="flex gap-3 pt-4">
            <Button className="flex-1 bg-blue-600 hover:bg-blue-700">
              Create Purchase Order
            </Button>
            <Button variant="outline" className="flex-1">
              View Order History
            </Button>
          </div>
        </div>
      </SheetContent>
    </Sheet>
  );
}
