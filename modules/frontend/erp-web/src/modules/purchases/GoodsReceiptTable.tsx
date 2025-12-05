import { Eye, Package } from "lucide-react";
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
import { GoodsReceiptModal } from "./GoodsReceiptModal";
import { useState } from "react";

interface GoodsReceipt {
  asn: string;
  supplier: string;
  eta: string;
  quantity: string;
  status: string;
  statusColor: string;
  poNumber: string;
  items: {
    product: string;
    orderedQty: number;
    unit: string;
  }[];
}

export function GoodsReceiptTable() {
  const [selectedReceipt, setSelectedReceipt] = useState<GoodsReceipt | null>(null);
  const [modalOpen, setModalOpen] = useState(false);
  const [modalMode, setModalMode] = useState<"record" | "view">("record");

  const receipts: GoodsReceipt[] = [
    {
      asn: "ASN-2025-089",
      supplier: "MediSupply Co",
      eta: "Nov 6, 2025",
      quantity: "1,200 units",
      status: "Pending Receipt",
      statusColor: "bg-yellow-100 text-yellow-700 hover:bg-yellow-100",
      poNumber: "PO-2025-156",
      items: [
        { product: "Amoxicillin 500mg", orderedQty: 500, unit: "Box" },
        { product: "Paracetamol 1g", orderedQty: 400, unit: "Box" },
        { product: "Ibuprofen 200mg", orderedQty: 300, unit: "Box" },
      ],
    },
    {
      asn: "ASN-2025-088",
      supplier: "PharmaCare Inc",
      eta: "Nov 6, 2025",
      quantity: "800 units",
      status: "Received",
      statusColor: "bg-blue-100 text-blue-700 hover:bg-blue-100",
      poNumber: "PO-2025-154",
      items: [
        { product: "Metformin 500mg", orderedQty: 800, unit: "Box" },
      ],
    },
    {
      asn: "ASN-2025-087",
      supplier: "HealthFirst Ltd",
      eta: "Nov 5, 2025",
      quantity: "1,500 units",
      status: "Inspected",
      statusColor: "bg-indigo-100 text-indigo-700 hover:bg-indigo-100",
      poNumber: "PO-2025-153",
      items: [
        { product: "Ciprofloxacin 500mg", orderedQty: 700, unit: "Box" },
        { product: "Azithromycin 250mg", orderedQty: 500, unit: "Box" },
        { product: "Doxycycline 100mg", orderedQty: 300, unit: "Box" },
      ],
    },
    {
      asn: "ASN-2025-086",
      supplier: "Global Pharma",
      eta: "Nov 4, 2025",
      quantity: "900 units",
      status: "Added to Stock",
      statusColor: "bg-green-100 text-green-700 hover:bg-green-100",
      poNumber: "PO-2025-151",
      items: [
        { product: "Lisinopril 10mg", orderedQty: 900, unit: "Box" },
      ],
    },
    {
      asn: "ASN-2025-085",
      supplier: "MedCare Solutions",
      eta: "Nov 3, 2025",
      quantity: "600 units",
      status: "Pending Receipt",
      statusColor: "bg-yellow-100 text-yellow-700 hover:bg-yellow-100",
      poNumber: "PO-2025-152",
      items: [
        { product: "Losartan 50mg", orderedQty: 450, unit: "Box" },
        { product: "Ramipril 5mg", orderedQty: 150, unit: "Box" },
      ],
    },
    {
      asn: "ASN-2025-084",
      supplier: "PharmaCare Inc",
      eta: "Nov 2, 2025",
      quantity: "1,100 units",
      status: "Added to Stock",
      statusColor: "bg-green-100 text-green-700 hover:bg-green-100",
      poNumber: "PO-2025-150",
      items: [
        { product: "Amlodipine 5mg", orderedQty: 550, unit: "Box" },
        { product: "Simvastatin 20mg", orderedQty: 550, unit: "Box" },
      ],
    },
  ];

  const handleRecordReceipt = (receipt: GoodsReceipt) => {
    setSelectedReceipt(receipt);
    setModalMode("record");
    setModalOpen(true);
  };

  const handleViewReceipt = (receipt: GoodsReceipt) => {
    setSelectedReceipt(receipt);
    setModalMode("view");
    setModalOpen(true);
  };

  return (
    <>
      <Card className="shadow-sm">
        <div className="p-6 border-b border-gray-200">
          <h3>Incoming Shipments</h3>
        </div>

        <div className="overflow-x-auto">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>ASN</TableHead>
                <TableHead>Supplier</TableHead>
                <TableHead>ETA</TableHead>
                <TableHead>Quantity</TableHead>
                <TableHead className="text-center">Status</TableHead>
                <TableHead className="text-center">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {receipts.map((receipt) => (
                <TableRow
                  key={receipt.asn}
                  className="hover:bg-gray-50 transition-colors hover:shadow-sm"
                >
                  <TableCell className="text-cyan-600">
                    {receipt.asn}
                  </TableCell>
                  <TableCell>{receipt.supplier}</TableCell>
                  <TableCell className="text-gray-600">{receipt.eta}</TableCell>
                  <TableCell className="text-gray-600">{receipt.quantity}</TableCell>
                  <TableCell className="text-center">
                    <Badge className={receipt.statusColor}>
                      {receipt.status}
                    </Badge>
                  </TableCell>
                  <TableCell className="text-center">
                    <div className="flex items-center justify-center gap-2">
                      {receipt.status === "Pending Receipt" ? (
                        <Button
                          variant="default"
                          size="sm"
                          className="gap-2 bg-blue-600 hover:bg-blue-700"
                          onClick={() => handleRecordReceipt(receipt)}
                        >
                          <Package className="w-4 h-4" />
                          Record
                        </Button>
                      ) : (
                        <Button
                          variant="ghost"
                          size="sm"
                          className="gap-2 hover:bg-cyan-50 hover:text-cyan-600"
                          onClick={() => handleViewReceipt(receipt)}
                        >
                          <Eye className="w-4 h-4" />
                          View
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
            Showing {receipts.length} shipments
          </p>
          <div className="flex items-center gap-2">
            <Button variant="outline" size="sm">Previous</Button>
            <Button variant="outline" size="sm">Next</Button>
          </div>
        </div>
      </Card>

      {/* Record/View Modal */}
      <GoodsReceiptModal
        open={modalOpen}
        onOpenChange={setModalOpen}
        receipt={selectedReceipt}
        mode={modalMode}
      />
    </>
  );
}
