import { X, CheckCircle, ArrowRight } from "lucide-react";
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogFooter,
} from "./ui/dialog";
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

interface PurchaseRequest {
  id: string;
  date: string;
  requestedBy: string;
  items: number;
  status: "Pending" | "Approved" | "Converted";
}

interface RequestDetailsModalProps {
  request: PurchaseRequest;
  isOpen: boolean;
  onClose: () => void;
  onApprove: () => void;
  onConvert: () => void;
}

export function RequestDetailsModal({
  request,
  isOpen,
  onClose,
  onApprove,
  onConvert,
}: RequestDetailsModalProps) {
  // Mock data for the requested items
  const requestedItems = [
    {
      product: "Amoxicillin 500mg",
      currentStock: 24,
      requestedQty: 60,
      unit: "Box",
      expiryPolicy: "≥180 days",
    },
    {
      product: "Paracetamol 1g",
      currentStock: 15,
      requestedQty: 40,
      unit: "Box",
      expiryPolicy: "≥90 days",
    },
    {
      product: "Ibuprofen 200mg",
      currentStock: 8,
      requestedQty: 30,
      unit: "Box",
      expiryPolicy: "≥120 days",
    },
  ];

  return (
    <Dialog open={isOpen} onOpenChange={onClose}>
      <DialogContent className="max-w-4xl max-h-[90vh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle className="flex items-center justify-between">
            <span>Purchase Request Details — {request.id}</span>
          </DialogTitle>
        </DialogHeader>

        {/* Request Information */}
        <div className="space-y-4 py-4">
          <div className="grid grid-cols-2 gap-6">
            <div>
              <p className="text-sm text-gray-600 mb-1">Requested By</p>
              <p>{request.requestedBy}</p>
            </div>
            <div>
              <p className="text-sm text-gray-600 mb-1">Request Date</p>
              <p>{request.date}</p>
            </div>
            <div>
              <p className="text-sm text-gray-600 mb-1">Urgency</p>
              <Badge className="bg-red-100 text-red-700 hover:bg-red-100">
                High
              </Badge>
            </div>
            <div>
              <p className="text-sm text-gray-600 mb-1">Status</p>
              <Badge
                className={
                  request.status === "Pending"
                    ? "bg-yellow-100 text-yellow-700 hover:bg-yellow-100"
                    : request.status === "Approved"
                    ? "bg-green-100 text-green-700 hover:bg-green-100"
                    : "bg-blue-100 text-blue-700 hover:bg-blue-100"
                }
              >
                {request.status}
              </Badge>
            </div>
          </div>

          <div>
            <p className="text-sm text-gray-600 mb-1">Comments</p>
            <div className="bg-gray-50 p-4 rounded-lg border border-gray-200">
              <p className="text-gray-700">
                Low stock on critical antibiotics. Immediate restocking required to meet patient demand and avoid stockouts.
              </p>
            </div>
          </div>
        </div>

        {/* Requested Items Table */}
        <div className="border rounded-lg overflow-hidden">
          <div className="bg-gray-50 px-4 py-3 border-b">
            <h4 className="text-sm">Requested Items</h4>
          </div>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Product</TableHead>
                <TableHead className="text-center">Current Stock</TableHead>
                <TableHead className="text-center">Requested Qty</TableHead>
                <TableHead className="text-center">Unit</TableHead>
                <TableHead>Expiry Policy</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {requestedItems.map((item, index) => (
                <TableRow key={index}>
                  <TableCell>{item.product}</TableCell>
                  <TableCell className="text-center">
                    <span
                      className={
                        item.currentStock < 20
                          ? "text-red-600"
                          : "text-gray-900"
                      }
                    >
                      {item.currentStock}
                    </span>
                  </TableCell>
                  <TableCell className="text-center">
                    {item.requestedQty}
                  </TableCell>
                  <TableCell className="text-center">{item.unit}</TableCell>
                  <TableCell>
                    <Badge variant="outline" className="text-xs">
                      {item.expiryPolicy}
                    </Badge>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </div>

        <DialogFooter className="gap-2">
          <Button variant="outline" onClick={onClose}>
            <X className="w-4 h-4 mr-2" />
            Close
          </Button>
          {request.status === "Pending" && (
            <>
              <Button
                variant="default"
                className="bg-blue-600 hover:bg-blue-700 gap-2"
                onClick={onConvert}
              >
                <ArrowRight className="w-4 h-4" />
                Convert to RFQ
              </Button>
              <Button
                variant="default"
                className="bg-green-600 hover:bg-green-700 gap-2"
                onClick={onApprove}
              >
                <CheckCircle className="w-4 h-4" />
                Approve Request
              </Button>
            </>
          )}
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
