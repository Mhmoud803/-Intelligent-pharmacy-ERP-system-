import { Eye, CheckCircle, XCircle } from "lucide-react";
import { Card } from "./ui/card";
import { Badge } from "./ui/badge";
import { Button } from "./ui/button";
import { Tabs, TabsList, TabsTrigger } from "./ui/tabs";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "./ui/table";
import { PODetailsSheet } from "./PODetailsSheet";
import { useState } from "react";

interface PurchaseOrder {
  poNumber: string;
  supplier: string;
  date: string;
  total: string;
  eta: string;
  status: string;
  statusColor: string;
  items: {
    product: string;
    quantity: number;
    unit: string;
    unitPrice: string;
    total: string;
  }[];
  paymentTerms: string;
  paymentStatus: string;
  deliveryAddress: string;
  timeline: {
    status: string;
    date: string;
    time: string;
    description: string;
  }[];
}

export function PurchaseOrdersTable() {
  const [selectedPO, setSelectedPO] = useState<PurchaseOrder | null>(null);
  const [sheetOpen, setSheetOpen] = useState(false);

  const purchaseOrders: PurchaseOrder[] = [
    {
      poNumber: "PO-2025-156",
      supplier: "MediSupply Co",
      date: "Nov 5, 2025",
      total: "$12,450",
      eta: "Nov 12, 2025",
      status: "Pending",
      statusColor: "bg-yellow-100 text-yellow-700 hover:bg-yellow-100",
      items: [
        { product: "Amoxicillin 500mg", quantity: 500, unit: "Box", unitPrice: "$12.50", total: "$6,250" },
        { product: "Paracetamol 1g", quantity: 400, unit: "Box", unitPrice: "$8.00", total: "$3,200" },
        { product: "Ibuprofen 200mg", quantity: 300, unit: "Box", unitPrice: "$10.00", total: "$3,000" },
      ],
      paymentTerms: "Net 30",
      paymentStatus: "Pending",
      deliveryAddress: "Main Warehouse, 123 Pharma St, City",
      timeline: [
        { status: "Order Placed", date: "Nov 5, 2025", time: "10:30 AM", description: "Purchase order created and sent to supplier" },
        { status: "Pending Approval", date: "Nov 5, 2025", time: "11:00 AM", description: "Awaiting manager approval" },
      ],
    },
    {
      poNumber: "PO-2025-155",
      supplier: "PharmaCare Inc",
      date: "Nov 4, 2025",
      total: "$8,900",
      eta: "Nov 15, 2025",
      status: "Approved",
      statusColor: "bg-blue-100 text-blue-700 hover:bg-blue-100",
      items: [
        { product: "Aspirin 75mg", quantity: 600, unit: "Box", unitPrice: "$7.50", total: "$4,500" },
        { product: "Omeprazole 20mg", quantity: 400, unit: "Box", unitPrice: "$11.00", total: "$4,400" },
      ],
      paymentTerms: "Net 45",
      paymentStatus: "Pending",
      deliveryAddress: "West Depot, 456 Medical Ave, City",
      timeline: [
        { status: "Order Placed", date: "Nov 4, 2025", time: "09:15 AM", description: "Purchase order created and sent to supplier" },
        { status: "Approved", date: "Nov 4, 2025", time: "02:30 PM", description: "Order approved by purchasing manager" },
        { status: "Supplier Confirmed", date: "Nov 4, 2025", time: "04:00 PM", description: "Supplier confirmed order acceptance" },
      ],
    },
    {
      poNumber: "PO-2025-154",
      supplier: "HealthFirst Ltd",
      date: "Nov 3, 2025",
      total: "$15,600",
      eta: "Nov 10, 2025",
      status: "Shipped",
      statusColor: "bg-indigo-100 text-indigo-700 hover:bg-indigo-100",
      items: [
        { product: "Metformin 500mg", quantity: 800, unit: "Box", unitPrice: "$9.50", total: "$7,600" },
        { product: "Atorvastatin 20mg", quantity: 500, unit: "Box", unitPrice: "$16.00", total: "$8,000" },
      ],
      paymentTerms: "Net 30",
      paymentStatus: "Pending",
      deliveryAddress: "Central Storage, 789 Health Blvd, City",
      timeline: [
        { status: "Order Placed", date: "Nov 3, 2025", time: "08:00 AM", description: "Purchase order created and sent to supplier" },
        { status: "Approved", date: "Nov 3, 2025", time: "10:30 AM", description: "Order approved by purchasing manager" },
        { status: "Supplier Confirmed", date: "Nov 3, 2025", time: "01:00 PM", description: "Supplier confirmed order acceptance" },
        { status: "Shipped", date: "Nov 5, 2025", time: "03:45 PM", description: "Order dispatched from supplier warehouse" },
      ],
    },
    {
      poNumber: "PO-2025-153",
      supplier: "Global Pharma",
      date: "Nov 2, 2025",
      total: "$22,300",
      eta: "Nov 9, 2025",
      status: "Delivered",
      statusColor: "bg-green-100 text-green-700 hover:bg-green-100",
      items: [
        { product: "Ciprofloxacin 500mg", quantity: 700, unit: "Box", unitPrice: "$14.00", total: "$9,800" },
        { product: "Azithromycin 250mg", quantity: 500, unit: "Box", unitPrice: "$15.00", total: "$7,500" },
        { product: "Doxycycline 100mg", quantity: 400, unit: "Box", unitPrice: "$12.50", total: "$5,000" },
      ],
      paymentTerms: "Net 30",
      paymentStatus: "Paid",
      deliveryAddress: "Main Warehouse, 123 Pharma St, City",
      timeline: [
        { status: "Order Placed", date: "Nov 2, 2025", time: "09:00 AM", description: "Purchase order created and sent to supplier" },
        { status: "Approved", date: "Nov 2, 2025", time: "11:00 AM", description: "Order approved by purchasing manager" },
        { status: "Supplier Confirmed", date: "Nov 2, 2025", time: "02:00 PM", description: "Supplier confirmed order acceptance" },
        { status: "Shipped", date: "Nov 4, 2025", time: "10:00 AM", description: "Order dispatched from supplier warehouse" },
        { status: "Delivered", date: "Nov 6, 2025", time: "02:30 PM", description: "Order received and verified at warehouse" },
      ],
    },
    {
      poNumber: "PO-2025-152",
      supplier: "MedCare Solutions",
      date: "Nov 1, 2025",
      total: "$6,750",
      eta: "Nov 14, 2025",
      status: "Delayed",
      statusColor: "bg-red-100 text-red-700 hover:bg-red-100",
      items: [
        { product: "Losartan 50mg", quantity: 450, unit: "Box", unitPrice: "$15.00", total: "$6,750" },
      ],
      paymentTerms: "Net 45",
      paymentStatus: "Pending",
      deliveryAddress: "West Depot, 456 Medical Ave, City",
      timeline: [
        { status: "Order Placed", date: "Nov 1, 2025", time: "10:00 AM", description: "Purchase order created and sent to supplier" },
        { status: "Approved", date: "Nov 1, 2025", time: "01:00 PM", description: "Order approved by purchasing manager" },
        { status: "Supplier Confirmed", date: "Nov 1, 2025", time: "03:30 PM", description: "Supplier confirmed order acceptance" },
        { status: "Delayed", date: "Nov 5, 2025", time: "09:00 AM", description: "Supplier reported delay due to stock shortage" },
      ],
    },
    {
      poNumber: "PO-2025-151",
      supplier: "PharmaCare Inc",
      date: "Oct 31, 2025",
      total: "$18,900",
      eta: "Nov 8, 2025",
      status: "Received",
      statusColor: "bg-green-100 text-green-700 hover:bg-green-100",
      items: [
        { product: "Lisinopril 10mg", quantity: 900, unit: "Box", unitPrice: "$10.00", total: "$9,000" },
        { product: "Amlodipine 5mg", quantity: 550, unit: "Box", unitPrice: "$18.00", total: "$9,900" },
      ],
      paymentTerms: "Net 30",
      paymentStatus: "Processing",
      deliveryAddress: "Central Storage, 789 Health Blvd, City",
      timeline: [
        { status: "Order Placed", date: "Oct 31, 2025", time: "08:30 AM", description: "Purchase order created and sent to supplier" },
        { status: "Approved", date: "Oct 31, 2025", time: "10:00 AM", description: "Order approved by purchasing manager" },
        { status: "Supplier Confirmed", date: "Oct 31, 2025", time: "11:30 AM", description: "Supplier confirmed order acceptance" },
        { status: "Shipped", date: "Nov 3, 2025", time: "02:00 PM", description: "Order dispatched from supplier warehouse" },
        { status: "Received", date: "Nov 6, 2025", time: "11:00 AM", description: "Order received and quality check in progress" },
      ],
    },
    {
      poNumber: "PO-2025-150",
      supplier: "MediSupply Co",
      date: "Oct 30, 2025",
      total: "$4,200",
      eta: "N/A",
      status: "Rejected",
      statusColor: "bg-red-100 text-red-700 hover:bg-red-100",
      items: [
        { product: "Expired Lot - Diclofenac", quantity: 300, unit: "Box", unitPrice: "$14.00", total: "$4,200" },
      ],
      paymentTerms: "Net 30",
      paymentStatus: "Cancelled",
      deliveryAddress: "Main Warehouse, 123 Pharma St, City",
      timeline: [
        { status: "Order Placed", date: "Oct 30, 2025", time: "09:00 AM", description: "Purchase order created and sent to supplier" },
        { status: "Approved", date: "Oct 30, 2025", time: "11:00 AM", description: "Order approved by purchasing manager" },
        { status: "Supplier Confirmed", date: "Oct 30, 2025", time: "02:00 PM", description: "Supplier confirmed order acceptance" },
        { status: "Rejected", date: "Nov 4, 2025", time: "10:00 AM", description: "Quality control rejected shipment - expiry date too close" },
      ],
    },
  ];

  const handleViewDetails = (po: PurchaseOrder) => {
    setSelectedPO(po);
    setSheetOpen(true);
  };

  return (
    <>
      <Card className="shadow-sm">
        <div className="p-6 border-b border-gray-200">
          <div className="flex items-center justify-between mb-6">
            <h3>All Purchase Orders</h3>
          </div>

          {/* Tabs */}
          <Tabs defaultValue="all">
            <TabsList>
              <TabsTrigger value="all">All</TabsTrigger>
              <TabsTrigger value="pending">Pending</TabsTrigger>
              <TabsTrigger value="approved">Approved</TabsTrigger>
              <TabsTrigger value="shipped">Shipped</TabsTrigger>
              <TabsTrigger value="received">Received</TabsTrigger>
              <TabsTrigger value="rejected">Rejected</TabsTrigger>
            </TabsList>
          </Tabs>
        </div>

        <div className="overflow-x-auto">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>PO Number</TableHead>
                <TableHead>Supplier</TableHead>
                <TableHead>Date</TableHead>
                <TableHead>Total</TableHead>
                <TableHead>ETA</TableHead>
                <TableHead className="text-center">Status</TableHead>
                <TableHead className="text-center">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {purchaseOrders.map((po) => (
                <TableRow
                  key={po.poNumber}
                  className="hover:bg-gray-50 transition-colors hover:shadow-sm cursor-pointer"
                  onClick={() => handleViewDetails(po)}
                >
                  <TableCell className="text-cyan-600">
                    {po.poNumber}
                  </TableCell>
                  <TableCell>{po.supplier}</TableCell>
                  <TableCell className="text-gray-600">{po.date}</TableCell>
                  <TableCell>{po.total}</TableCell>
                  <TableCell className="text-gray-600">{po.eta}</TableCell>
                  <TableCell className="text-center">
                    <Badge className={po.statusColor}>
                      {po.status}
                    </Badge>
                  </TableCell>
                  <TableCell className="text-center">
                    <div className="flex items-center justify-center gap-2" onClick={(e) => e.stopPropagation()}>
                      <Button
                        variant="ghost"
                        size="sm"
                        className="gap-2 hover:bg-cyan-50 hover:text-cyan-600"
                        onClick={() => handleViewDetails(po)}
                      >
                        <Eye className="w-4 h-4" />
                        View
                      </Button>
                      {po.status === "Pending" && (
                        <>
                          <Button
                            variant="ghost"
                            size="sm"
                            className="gap-2 hover:bg-green-50 hover:text-green-600"
                          >
                            <CheckCircle className="w-4 h-4" />
                            Approve
                          </Button>
                          <Button
                            variant="ghost"
                            size="sm"
                            className="gap-2 hover:bg-red-50 hover:text-red-600"
                          >
                            <XCircle className="w-4 h-4" />
                            Cancel
                          </Button>
                        </>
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
            Showing {purchaseOrders.length} purchase orders
          </p>
          <div className="flex items-center gap-2">
            <Button variant="outline" size="sm">Previous</Button>
            <Button variant="outline" size="sm">Next</Button>
          </div>
        </div>
      </Card>

      {/* Side Drawer */}
      <PODetailsSheet
        open={sheetOpen}
        onOpenChange={setSheetOpen}
        purchaseOrder={selectedPO}
      />
    </>
  );
}
