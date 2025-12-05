import { Eye, GitCompare, ArrowRight } from "lucide-react";
import { Card } from "./ui/card";
import { Badge } from "./ui/badge";
import { Button } from "./ui/button";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "./ui/table";

export function ExistingRFQsTable() {
  const rfqs = [
    {
      id: "RFQ-2024-105",
      product: "Amoxicillin 500mg",
      vendors: "3 Vendors",
      date: "Nov 4, 2025",
      status: "Pending",
      statusColor: "bg-yellow-100 text-yellow-700 hover:bg-yellow-100",
    },
    {
      id: "RFQ-2024-104",
      product: "Paracetamol 1g",
      vendors: "4 Vendors",
      date: "Nov 2, 2025",
      status: "Received",
      statusColor: "bg-green-100 text-green-700 hover:bg-green-100",
    },
    {
      id: "RFQ-2024-103",
      product: "Ibuprofen 200mg",
      vendors: "2 Vendors",
      date: "Oct 30, 2025",
      status: "Closed",
      statusColor: "bg-gray-100 text-gray-700 hover:bg-gray-100",
    },
    {
      id: "RFQ-2024-102",
      product: "Aspirin 75mg",
      vendors: "5 Vendors",
      date: "Oct 28, 2025",
      status: "Received",
      statusColor: "bg-green-100 text-green-700 hover:bg-green-100",
    },
    {
      id: "RFQ-2024-101",
      product: "Omeprazole 20mg",
      vendors: "3 Vendors",
      date: "Oct 25, 2025",
      status: "Pending",
      statusColor: "bg-yellow-100 text-yellow-700 hover:bg-yellow-100",
    },
    {
      id: "RFQ-2024-100",
      product: "Metformin 500mg",
      vendors: "4 Vendors",
      date: "Oct 22, 2025",
      status: "Closed",
      statusColor: "bg-gray-100 text-gray-700 hover:bg-gray-100",
    },
    {
      id: "RFQ-2024-099",
      product: "Atorvastatin 20mg",
      vendors: "2 Vendors",
      date: "Oct 20, 2025",
      status: "Received",
      statusColor: "bg-green-100 text-green-700 hover:bg-green-100",
    },
  ];

  return (
    <Card className="shadow-sm">
      <div className="p-6 border-b border-gray-200">
        <h3>Existing RFQs</h3>
      </div>

      <div className="overflow-x-auto">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>RFQ ID</TableHead>
              <TableHead>Product</TableHead>
              <TableHead>Vendors Sent</TableHead>
              <TableHead>Date</TableHead>
              <TableHead className="text-center">Status</TableHead>
              <TableHead className="text-center">Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {rfqs.map((rfq) => (
              <TableRow key={rfq.id} className="hover:bg-gray-50 transition-colors hover:shadow-sm">
                <TableCell className="text-cyan-600">
                  {rfq.id}
                </TableCell>
                <TableCell>{rfq.product}</TableCell>
                <TableCell className="text-gray-600">{rfq.vendors}</TableCell>
                <TableCell className="text-gray-600">{rfq.date}</TableCell>
                <TableCell className="text-center">
                  <Badge className={rfq.statusColor}>
                    {rfq.status}
                  </Badge>
                </TableCell>
                <TableCell className="text-center">
                  <div className="flex items-center justify-center gap-2">
                    <Button 
                      variant="ghost" 
                      size="sm" 
                      className="gap-2 hover:bg-cyan-50 hover:text-cyan-600"
                    >
                      <Eye className="w-4 h-4" />
                      View
                    </Button>
                    {rfq.status === "Received" && (
                      <Button
                        variant="outline"
                        size="sm"
                        className="gap-2 hover:bg-blue-50 hover:text-blue-600 hover:border-blue-300"
                      >
                        <GitCompare className="w-4 h-4" />
                        Compare
                      </Button>
                    )}
                  </div>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </div>

      <div className="p-6 border-t border-gray-200 flex justify-between items-center">
        <p className="text-sm text-gray-600">
          Showing {rfqs.length} RFQs
        </p>
        <button className="flex items-center gap-2 text-cyan-600 hover:text-cyan-700 transition-colors">
          <span>View All RFQs</span>
          <ArrowRight className="w-4 h-4" />
        </button>
      </div>
    </Card>
  );
}
