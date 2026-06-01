import { Eye, RotateCcw, FileText, CheckCircle, Upload, Clock } from "lucide-react";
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
import { ReturnDetailsModal } from "./ReturnDetailsModal";
import { useState } from "react";

interface SupplierReturn {
  returnId: string;
  product: string;
  quantity: string;
  reason: string;
  supplier: string;
  status: string;
  statusColor: string;
  date: string;
  poNumber: string;
  lotNumber: string;
  expiryDate: string;
  condition: string;
  requestedBy: string;
  currentStep: number; // 1-4 for flow bar
}

export function ReturnsTable() {
  const [selectedReturn, setSelectedReturn] = useState<SupplierReturn | null>(null);
  const [modalOpen, setModalOpen] = useState(false);

  const returns: SupplierReturn[] = [
    {
      returnId: "RET-2025-034",
      product: "Amoxicillin 500mg",
      quantity: "100 Box",
      reason: "Damaged packaging",
      supplier: "MediSupply Co",
      status: "Pending",
      statusColor: "bg-yellow-100 text-yellow-700 hover:bg-yellow-100",
      date: "Nov 5, 2025",
      poNumber: "PO-2025-156",
      lotNumber: "LOT-2025-A123",
      expiryDate: "Dec 2026",
      condition: "Damaged packaging, product intact",
      requestedBy: "John Smith",
      currentStep: 1,
    },
    {
      returnId: "RET-2025-033",
      product: "Paracetamol 1g",
      quantity: "50 Box",
      reason: "Wrong product received",
      supplier: "PharmaCare Inc",
      status: "Supplier Approved",
      statusColor: "bg-blue-100 text-blue-700 hover:bg-blue-100",
      date: "Nov 4, 2025",
      poNumber: "PO-2025-155",
      lotNumber: "LOT-2025-B456",
      expiryDate: "Jan 2027",
      condition: "Wrong specification",
      requestedBy: "Sarah Johnson",
      currentStep: 2,
    },
    {
      returnId: "RET-2025-032",
      product: "Ibuprofen 200mg",
      quantity: "75 Box",
      reason: "Near expiry (< 6 months)",
      supplier: "HealthFirst Ltd",
      status: "Returned",
      statusColor: "bg-green-100 text-green-700 hover:bg-green-100",
      date: "Nov 3, 2025",
      poNumber: "PO-2025-154",
      lotNumber: "LOT-2025-C789",
      expiryDate: "Mar 2026",
      condition: "Short expiry date",
      requestedBy: "Mike Davis",
      currentStep: 3,
    },
    {
      returnId: "RET-2025-031",
      product: "Aspirin 75mg",
      quantity: "120 Box",
      reason: "Quality issue - discoloration",
      supplier: "Global Pharma",
      status: "Credit Note Received",
      statusColor: "bg-green-100 text-green-700 hover:bg-green-100",
      date: "Nov 2, 2025",
      poNumber: "PO-2025-153",
      lotNumber: "LOT-2025-D012",
      expiryDate: "Aug 2026",
      condition: "Product discoloration detected",
      requestedBy: "Emma Wilson",
      currentStep: 4,
    },
    {
      returnId: "RET-2025-030",
      product: "Omeprazole 20mg",
      quantity: "40 Box",
      reason: "Quantity discrepancy",
      supplier: "MedCare Solutions",
      status: "Rejected",
      statusColor: "bg-red-100 text-red-700 hover:bg-red-100",
      date: "Nov 1, 2025",
      poNumber: "PO-2025-152",
      lotNumber: "LOT-2025-E345",
      expiryDate: "Jun 2026",
      condition: "Supplier rejected claim - no evidence",
      requestedBy: "John Smith",
      currentStep: 2,
    },
    {
      returnId: "RET-2025-029",
      product: "Metformin 500mg",
      quantity: "200 Box",
      reason: "Temperature deviation during transit",
      supplier: "PharmaCare Inc",
      status: "Pending",
      statusColor: "bg-yellow-100 text-yellow-700 hover:bg-yellow-100",
      date: "Oct 31, 2025",
      poNumber: "PO-2025-151",
      lotNumber: "LOT-2025-F678",
      expiryDate: "Sep 2026",
      condition: "Cold chain breach detected",
      requestedBy: "Sarah Johnson",
      currentStep: 1,
    },
    {
      returnId: "RET-2025-028",
      product: "Atorvastatin 20mg",
      quantity: "90 Box",
      reason: "Expired on arrival",
      supplier: "MediSupply Co",
      status: "Returned",
      statusColor: "bg-green-100 text-green-700 hover:bg-green-100",
      date: "Oct 30, 2025",
      poNumber: "PO-2025-150",
      lotNumber: "LOT-2025-G901",
      expiryDate: "Oct 2025",
      condition: "Already expired",
      requestedBy: "Mike Davis",
      currentStep: 3,
    },
  ];

  const handleViewReturn = (returnItem: SupplierReturn) => {
    setSelectedReturn(returnItem);
    setModalOpen(true);
  };

  return (
    <>
      <Card className="shadow-sm">
        {/* Flow Bar */}
        <div className="p-6 border-b border-gray-200">
          <h3 className="mb-6">Return Process Flow</h3>
          
          <div className="flex items-center justify-between px-8 py-4 bg-gray-50 rounded-lg">
            <div className="flex flex-col items-center gap-2">
              <div className="w-10 h-10 rounded-full bg-yellow-500 text-white flex items-center justify-center">
                <FileText className="w-5 h-5" />
              </div>
              <p className="text-sm">Request</p>
            </div>
            <div className="flex-1 h-1 mx-3 bg-gray-300" />
            <div className="flex flex-col items-center gap-2">
              <div className="w-10 h-10 rounded-full bg-blue-500 text-white flex items-center justify-center">
                <Clock className="w-5 h-5" />
              </div>
              <p className="text-sm">Supplier Approval</p>
            </div>
            <div className="flex-1 h-1 mx-3 bg-gray-300" />
            <div className="flex flex-col items-center gap-2">
              <div className="w-10 h-10 rounded-full bg-green-500 text-white flex items-center justify-center">
                <CheckCircle className="w-5 h-5" />
              </div>
              <p className="text-sm">Returned</p>
            </div>
            <div className="flex-1 h-1 mx-3 bg-gray-300" />
            <div className="flex flex-col items-center gap-2">
              <div className="w-10 h-10 rounded-full bg-green-600 text-white flex items-center justify-center">
                <Upload className="w-5 h-5" />
              </div>
              <p className="text-sm">Credit Note</p>
            </div>
          </div>
        </div>

        {/* Table */}
        <div className="p-6 border-b border-gray-200">
          <h3>All Return Requests</h3>
        </div>

        <div className="overflow-x-auto">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Return ID</TableHead>
                <TableHead>Product</TableHead>
                <TableHead>Quantity</TableHead>
                <TableHead>Reason</TableHead>
                <TableHead>Supplier</TableHead>
                <TableHead className="text-center">Status</TableHead>
                <TableHead>Date</TableHead>
                <TableHead className="text-center">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {returns.map((returnItem) => (
                <TableRow
                  key={returnItem.returnId}
                  className="hover:bg-gray-50 transition-colors hover:shadow-sm"
                >
                  <TableCell className="text-cyan-600">
                    {returnItem.returnId}
                  </TableCell>
                  <TableCell>{returnItem.product}</TableCell>
                  <TableCell className="text-gray-600">{returnItem.quantity}</TableCell>
                  <TableCell className="text-gray-600">{returnItem.reason}</TableCell>
                  <TableCell>{returnItem.supplier}</TableCell>
                  <TableCell className="text-center">
                    <Badge className={returnItem.statusColor}>
                      {returnItem.status}
                    </Badge>
                  </TableCell>
                  <TableCell className="text-gray-600">{returnItem.date}</TableCell>
                  <TableCell className="text-center">
                    <div className="flex items-center justify-center gap-2">
                      <Button
                        variant="ghost"
                        size="sm"
                        className="gap-2 hover:bg-cyan-50 hover:text-cyan-600"
                        onClick={() => handleViewReturn(returnItem)}
                      >
                        <Eye className="w-4 h-4" />
                        View
                      </Button>
                      {returnItem.status === "Returned" && (
                        <Button
                          variant="ghost"
                          size="sm"
                          className="gap-2 hover:bg-green-50 hover:text-green-600"
                          onClick={() => handleViewReturn(returnItem)}
                        >
                          <Upload className="w-4 h-4" />
                          Upload Credit Note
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
            Showing {returns.length} return requests
          </p>
          <div className="flex items-center gap-2">
            <Button variant="outline" size="sm">Previous</Button>
            <Button variant="outline" size="sm">Next</Button>
          </div>
        </div>
      </Card>

      {/* Return Details Modal */}
      <ReturnDetailsModal
        open={modalOpen}
        onOpenChange={setModalOpen}
        returnItem={selectedReturn}
      />
    </>
  );
}
