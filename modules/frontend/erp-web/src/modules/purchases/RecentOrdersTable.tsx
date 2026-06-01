import React from "react";
import { Eye, FileText, Download, ArrowRight } from "lucide-react";
import { Card } from "./ui/card";
import { Badge } from "./ui/badge";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "./ui/table";

export function RecentOrdersTable() {
  const orders = [
    {
      poNumber: "PO-2024-1156",
      supplier: "MediSupply Co",
      date: "Nov 3, 2025",
      items: 24,
      amount: "$12,450",
      status: "Delivered",
      statusColor: "bg-green-100 text-green-700 hover:bg-green-100",
    },
    {
      poNumber: "PO-2024-1155",
      supplier: "PharmaCare Inc",
      date: "Nov 2, 2025",
      items: 18,
      amount: "$8,920",
      status: "Pending",
      statusColor: "bg-yellow-100 text-yellow-700 hover:bg-yellow-100",
    },
    {
      poNumber: "PO-2024-1154",
      supplier: "HealthFirst Ltd",
      date: "Nov 1, 2025",
      items: 32,
      amount: "$15,670",
      status: "Delayed",
      statusColor: "bg-red-100 text-red-700 hover:bg-red-100",
    },
    {
      poNumber: "PO-2024-1153",
      supplier: "Global Pharma",
      date: "Oct 31, 2025",
      items: 15,
      amount: "$6,340",
      status: "Delivered",
      statusColor: "bg-green-100 text-green-700 hover:bg-green-100",
    },
    {
      poNumber: "PO-2024-1152",
      supplier: "MediSupply Co",
      date: "Oct 30, 2025",
      items: 28,
      amount: "$11,200",
      status: "Delivered",
      statusColor: "bg-green-100 text-green-700 hover:bg-green-100",
    },
    {
      poNumber: "PO-2024-1151",
      supplier: "PharmaCare Inc",
      date: "Oct 29, 2025",
      items: 21,
      amount: "$9,850",
      status: "Pending",
      statusColor: "bg-yellow-100 text-yellow-700 hover:bg-yellow-100",
    },
  ];

  return (
    <Card className="shadow-sm">
      <div className="p-6 border-b border-gray-200">
        <h3>Recent Purchase Orders</h3>
      </div>
      
      <div className="overflow-x-auto">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>PO Number</TableHead>
              <TableHead>Supplier</TableHead>
              <TableHead>Date</TableHead>
              <TableHead className="text-center">Items</TableHead>
              <TableHead className="text-right">Amount</TableHead>
              <TableHead className="text-center">Status</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {orders.map((order) => (
              <TableRow key={order.poNumber} className="hover:bg-gray-50">
                <TableCell className="text-cyan-600">
                  {order.poNumber}
                </TableCell>
                <TableCell>{order.supplier}</TableCell>
                <TableCell className="text-gray-600">{order.date}</TableCell>
                <TableCell className="text-center">{order.items}</TableCell>
                <TableCell className="text-right">{order.amount}</TableCell>
                <TableCell className="text-center">
                  <Badge className={order.statusColor}>
                    {order.status}
                  </Badge>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </div>

      <div className="p-6 border-t border-gray-200 flex justify-end">
        <button className="flex items-center gap-2 text-cyan-600 hover:text-cyan-700 transition-colors">
          <span>View All Orders</span>
          <ArrowRight className="w-4 h-4" />
        </button>
      </div>
    </Card>
  );
}
