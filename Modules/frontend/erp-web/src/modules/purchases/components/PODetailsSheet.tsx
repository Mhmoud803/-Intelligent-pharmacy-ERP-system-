import { CheckCircle, XCircle, FileText, Package, CreditCard, MapPin } from "lucide-react";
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
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "./ui/table";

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

interface PODetailsSheetProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  purchaseOrder: PurchaseOrder | null;
}

export function PODetailsSheet({ open, onOpenChange, purchaseOrder }: PODetailsSheetProps) {
  if (!purchaseOrder) return null;

  return (
    <Sheet open={open} onOpenChange={onOpenChange}>
      <SheetContent className="w-full sm:max-w-2xl overflow-y-auto">
        <SheetHeader>
          <SheetTitle className="flex items-center justify-between">
            <span>Purchase Order Details</span>
            <Badge className={purchaseOrder.statusColor}>
              {purchaseOrder.status}
            </Badge>
          </SheetTitle>
          <SheetDescription>
            {purchaseOrder.poNumber} • {purchaseOrder.supplier}
          </SheetDescription>
        </SheetHeader>

        <div className="mt-6 space-y-6">
          {/* Order Summary */}
          <div className="grid grid-cols-2 gap-4 p-4 bg-gray-50 rounded-lg">
            <div>
              <p className="text-sm text-gray-600 mb-1">Order Date</p>
              <p>{purchaseOrder.date}</p>
            </div>
            <div>
              <p className="text-sm text-gray-600 mb-1">Expected Delivery</p>
              <p>{purchaseOrder.eta}</p>
            </div>
            <div>
              <p className="text-sm text-gray-600 mb-1">Total Amount</p>
              <p className="text-cyan-600">{purchaseOrder.total}</p>
            </div>
            <div>
              <p className="text-sm text-gray-600 mb-1">Supplier</p>
              <p>{purchaseOrder.supplier}</p>
            </div>
          </div>

          <Separator />

          {/* Items Section */}
          <div>
            <div className="flex items-center gap-2 mb-4">
              <Package className="w-5 h-5 text-gray-600" />
              <h3>Order Items</h3>
            </div>
            <div className="border border-gray-200 rounded-lg overflow-hidden">
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Product</TableHead>
                    <TableHead className="text-center">Qty</TableHead>
                    <TableHead className="text-center">Unit</TableHead>
                    <TableHead className="text-right">Price</TableHead>
                    <TableHead className="text-right">Total</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {purchaseOrder.items.map((item, index) => (
                    <TableRow key={index}>
                      <TableCell>{item.product}</TableCell>
                      <TableCell className="text-center">{item.quantity}</TableCell>
                      <TableCell className="text-center">{item.unit}</TableCell>
                      <TableCell className="text-right">{item.unitPrice}</TableCell>
                      <TableCell className="text-right">{item.total}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </div>
          </div>

          <Separator />

          {/* Payment Information */}
          <div>
            <div className="flex items-center gap-2 mb-4">
              <CreditCard className="w-5 h-5 text-gray-600" />
              <h3>Payment Information</h3>
            </div>
            <div className="grid grid-cols-2 gap-4 p-4 bg-gray-50 rounded-lg">
              <div>
                <p className="text-sm text-gray-600 mb-1">Payment Terms</p>
                <p>{purchaseOrder.paymentTerms}</p>
              </div>
              <div>
                <p className="text-sm text-gray-600 mb-1">Payment Status</p>
                <Badge
                  className={
                    purchaseOrder.paymentStatus === "Paid"
                      ? "bg-green-100 text-green-700 hover:bg-green-100"
                      : purchaseOrder.paymentStatus === "Processing"
                      ? "bg-blue-100 text-blue-700 hover:bg-blue-100"
                      : purchaseOrder.paymentStatus === "Cancelled"
                      ? "bg-red-100 text-red-700 hover:bg-red-100"
                      : "bg-yellow-100 text-yellow-700 hover:bg-yellow-100"
                  }
                >
                  {purchaseOrder.paymentStatus}
                </Badge>
              </div>
            </div>
          </div>

          <Separator />

          {/* Delivery Address */}
          <div>
            <div className="flex items-center gap-2 mb-4">
              <MapPin className="w-5 h-5 text-gray-600" />
              <h3>Delivery Address</h3>
            </div>
            <div className="p-4 bg-gray-50 rounded-lg">
              <p>{purchaseOrder.deliveryAddress}</p>
            </div>
          </div>

          <Separator />

          {/* Status Timeline */}
          <div>
            <div className="flex items-center gap-2 mb-4">
              <FileText className="w-5 h-5 text-gray-600" />
              <h3>Order Timeline</h3>
            </div>
            <div className="space-y-4">
              {purchaseOrder.timeline.map((event, index) => (
                <div key={index} className="flex gap-4">
                  <div className="flex flex-col items-center">
                    <div
                      className={`w-3 h-3 rounded-full ${
                        index === purchaseOrder.timeline.length - 1
                          ? "bg-cyan-500"
                          : "bg-gray-300"
                      }`}
                    />
                    {index !== purchaseOrder.timeline.length - 1 && (
                      <div className="w-0.5 h-full bg-gray-200 mt-1" />
                    )}
                  </div>
                  <div className="flex-1 pb-4">
                    <div className="flex items-start justify-between mb-1">
                      <p className="font-medium">{event.status}</p>
                      <p className="text-sm text-gray-500">
                        {event.date} • {event.time}
                      </p>
                    </div>
                    <p className="text-sm text-gray-600">{event.description}</p>
                  </div>
                </div>
              ))}
            </div>
          </div>

          <Separator />

          {/* Action Buttons */}
          <div className="flex gap-3 pt-4">
            {purchaseOrder.status === "Pending" && (
              <>
                <Button className="flex-1 bg-green-600 hover:bg-green-700 gap-2">
                  <CheckCircle className="w-4 h-4" />
                  Approve Order
                </Button>
                <Button variant="destructive" className="flex-1 gap-2">
                  <XCircle className="w-4 h-4" />
                  Cancel Order
                </Button>
              </>
            )}
            {purchaseOrder.status === "Shipped" && (
              <Button className="flex-1 bg-blue-600 hover:bg-blue-700 gap-2">
                <CheckCircle className="w-4 h-4" />
                Mark as Received
              </Button>
            )}
            {purchaseOrder.status === "Delivered" || purchaseOrder.status === "Received" ? (
              <Button className="flex-1 bg-cyan-600 hover:bg-cyan-700 gap-2">
                <FileText className="w-4 h-4" />
                Generate Invoice
              </Button>
            ) : null}
          </div>
        </div>
      </SheetContent>
    </Sheet>
  );
}
