import { Upload, AlertTriangle, XCircle, Check, Package, ClipboardCheck, Archive } from "lucide-react";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "./ui/dialog";
import { Button } from "./ui/button";
import { Input } from "./ui/input";
import { Label } from "./ui/label";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "./ui/select";
import { Alert, AlertDescription } from "./ui/alert";
import { Separator } from "./ui/separator";
import { useState } from "react";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "./ui/table";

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

interface GoodsReceiptModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  receipt: GoodsReceipt | null;
  mode: "record" | "view";
}

export function GoodsReceiptModal({ open, onOpenChange, receipt, mode }: GoodsReceiptModalProps) {
  const [expiryDate, setExpiryDate] = useState("");
  const [fileName, setFileName] = useState("");

  if (!receipt) return null;

  // Calculate expiry warning
  const getExpiryWarning = (expiryDateStr: string) => {
    if (!expiryDateStr) return null;
    
    const expiry = new Date(expiryDateStr);
    const today = new Date();
    const diffTime = expiry.getTime() - today.getTime();
    const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24));
    const diffMonths = diffDays / 30;

    if (diffMonths < 3) {
      return {
        type: "error",
        icon: <XCircle className="w-5 h-5" />,
        message: "Critical: Expiry date is less than 3 months. This product cannot be accepted.",
      };
    } else if (diffMonths < 6) {
      return {
        type: "warning",
        icon: <AlertTriangle className="w-5 h-5" />,
        message: "Warning: Expiry date is less than 6 months. Please verify with quality control.",
      };
    }
    return null;
  };

  const expiryWarning = getExpiryWarning(expiryDate);

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (file) {
      setFileName(file.name);
    }
  };

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-3xl max-h-[90vh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>
            {mode === "record" ? "Record Goods Receipt" : "Goods Receipt Details"} — {receipt.asn}
          </DialogTitle>
          <DialogDescription>
            PO: {receipt.poNumber} • Supplier: {receipt.supplier}
          </DialogDescription>
        </DialogHeader>

        {/* Progress Tracker */}
        <div className="flex items-center justify-between px-8 py-6 bg-gray-50 rounded-lg">
          <div className="flex flex-col items-center gap-2">
            <div className={`w-12 h-12 rounded-full flex items-center justify-center ${
              receipt.status === "Pending Receipt" 
                ? "bg-yellow-100 text-yellow-700" 
                : "bg-green-500 text-white"
            }`}>
              <Package className="w-6 h-6" />
            </div>
            <p className="text-sm">Received</p>
          </div>
          <div className={`flex-1 h-1 mx-4 ${
            receipt.status === "Inspected" || receipt.status === "Added to Stock"
              ? "bg-green-500" 
              : "bg-gray-200"
          }`} />
          <div className="flex flex-col items-center gap-2">
            <div className={`w-12 h-12 rounded-full flex items-center justify-center ${
              receipt.status === "Inspected" || receipt.status === "Added to Stock"
                ? "bg-green-500 text-white" 
                : receipt.status === "Received"
                ? "bg-blue-100 text-blue-700"
                : "bg-gray-200 text-gray-400"
            }`}>
              <ClipboardCheck className="w-6 h-6" />
            </div>
            <p className="text-sm">Inspected</p>
          </div>
          <div className={`flex-1 h-1 mx-4 ${
            receipt.status === "Added to Stock"
              ? "bg-green-500" 
              : "bg-gray-200"
          }`} />
          <div className="flex flex-col items-center gap-2">
            <div className={`w-12 h-12 rounded-full flex items-center justify-center ${
              receipt.status === "Added to Stock"
                ? "bg-green-500 text-white" 
                : "bg-gray-200 text-gray-400"
            }`}>
              <Archive className="w-6 h-6" />
            </div>
            <p className="text-sm">Added to Stock</p>
          </div>
        </div>

        <Separator />

        {/* Items List */}
        <div>
          <h3 className="mb-4">Items in Shipment</h3>
          <div className="border border-gray-200 rounded-lg overflow-hidden">
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Product</TableHead>
                  <TableHead className="text-center">Ordered Qty</TableHead>
                  <TableHead className="text-center">Unit</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {receipt.items.map((item, index) => (
                  <TableRow key={index}>
                    <TableCell>{item.product}</TableCell>
                    <TableCell className="text-center">{item.orderedQty}</TableCell>
                    <TableCell className="text-center">{item.unit}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
        </div>

        {mode === "record" && (
          <>
            <Separator />

            {/* Receipt Form */}
            <div className="space-y-4">
              <h3>Inspection Details</h3>

              <div className="grid grid-cols-2 gap-4">
                <div>
                  <Label htmlFor="lot-no">Lot Number *</Label>
                  <Input
                    id="lot-no"
                    placeholder="Enter lot number"
                    className="mt-2"
                  />
                </div>

                <div>
                  <Label htmlFor="expiry-date">Expiry Date *</Label>
                  <Input
                    id="expiry-date"
                    type="date"
                    className="mt-2"
                    value={expiryDate}
                    onChange={(e) => setExpiryDate(e.target.value)}
                  />
                </div>

                <div>
                  <Label htmlFor="qty-received">Quantity Received *</Label>
                  <Input
                    id="qty-received"
                    type="number"
                    placeholder="Enter quantity"
                    className="mt-2"
                  />
                </div>

                <div>
                  <Label htmlFor="condition">Condition *</Label>
                  <Select>
                    <SelectTrigger id="condition" className="mt-2">
                      <SelectValue placeholder="Select condition" />
                    </SelectTrigger>
                    <SelectContent>
                      <SelectItem value="good">Good - No Issues</SelectItem>
                      <SelectItem value="minor">Minor Damage - Acceptable</SelectItem>
                      <SelectItem value="major">Major Damage - Reject</SelectItem>
                      <SelectItem value="expired">Expired/Near Expiry</SelectItem>
                    </SelectContent>
                  </Select>
                </div>
              </div>

              {/* Expiry Warning */}
              {expiryWarning && (
                <Alert variant={expiryWarning.type === "error" ? "destructive" : "default"} 
                       className={expiryWarning.type === "warning" ? "border-yellow-500 bg-yellow-50" : ""}>
                  <div className="flex items-start gap-3">
                    {expiryWarning.icon}
                    <AlertDescription className={expiryWarning.type === "warning" ? "text-yellow-800" : ""}>
                      {expiryWarning.message}
                    </AlertDescription>
                  </div>
                </Alert>
              )}

              {/* File Upload */}
              <div>
                <Label htmlFor="upload-file">Upload Documents (Optional)</Label>
                <div className="mt-2">
                  <label
                    htmlFor="upload-file"
                    className="flex items-center justify-center w-full h-32 px-4 transition border-2 border-gray-300 border-dashed rounded-lg cursor-pointer hover:border-gray-400 hover:bg-gray-50"
                  >
                    <div className="flex flex-col items-center gap-2">
                      <Upload className="w-8 h-8 text-gray-400" />
                      <span className="text-sm text-gray-600">
                        {fileName || "Click to upload delivery note, invoice, or photos"}
                      </span>
                      <span className="text-xs text-gray-500">
                        PDF, JPG, PNG up to 10MB
                      </span>
                    </div>
                    <input
                      id="upload-file"
                      type="file"
                      className="hidden"
                      accept=".pdf,.jpg,.jpeg,.png"
                      onChange={handleFileChange}
                    />
                  </label>
                </div>
              </div>
            </div>
          </>
        )}

        {mode === "view" && (
          <>
            <Separator />
            
            {/* View Mode - Show recorded data */}
            <div className="space-y-4">
              <h3>Recorded Information</h3>
              
              <div className="grid grid-cols-2 gap-4 p-4 bg-gray-50 rounded-lg">
                <div>
                  <p className="text-sm text-gray-600 mb-1">Lot Number</p>
                  <p>LOT-2025-A4567</p>
                </div>
                <div>
                  <p className="text-sm text-gray-600 mb-1">Expiry Date</p>
                  <p>May 15, 2026</p>
                </div>
                <div>
                  <p className="text-sm text-gray-600 mb-1">Quantity Received</p>
                  <p>1,200 units</p>
                </div>
                <div>
                  <p className="text-sm text-gray-600 mb-1">Condition</p>
                  <p className="text-green-600">Good - No Issues</p>
                </div>
                <div className="col-span-2">
                  <p className="text-sm text-gray-600 mb-1">Received By</p>
                  <p>John Smith - Nov 6, 2025 10:30 AM</p>
                </div>
              </div>

              <Alert className="border-green-500 bg-green-50">
                <Check className="w-5 h-5 text-green-600" />
                <AlertDescription className="text-green-800">
                  Goods receipt successfully recorded and quality inspection passed.
                </AlertDescription>
              </Alert>
            </div>
          </>
        )}

        <DialogFooter>
          <Button variant="outline" onClick={() => onOpenChange(false)}>
            Cancel
          </Button>
          {mode === "record" && (
            <Button 
              className="bg-blue-600 hover:bg-blue-700" 
              disabled={expiryWarning?.type === "error"}
            >
              Complete Receipt & Inspection
            </Button>
          )}
          {mode === "view" && receipt.status === "Inspected" && (
            <Button className="bg-green-600 hover:bg-green-700">
              Add to Stock
            </Button>
          )}
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
