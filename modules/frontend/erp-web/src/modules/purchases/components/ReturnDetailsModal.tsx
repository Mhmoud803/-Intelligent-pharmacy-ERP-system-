import { Upload, FileText, Package, User, Calendar, AlertCircle } from "lucide-react";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "./ui/dialog";
import { Button } from "./ui/button";
import { Badge } from "./ui/badge";
import { Separator } from "./ui/separator";
import { Alert, AlertDescription } from "./ui/alert";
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
  currentStep: number;
}

interface ReturnDetailsModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  returnItem: SupplierReturn | null;
}

export function ReturnDetailsModal({ open, onOpenChange, returnItem }: ReturnDetailsModalProps) {
  const [fileName, setFileName] = useState("");

  if (!returnItem) return null;

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (file) {
      setFileName(file.name);
    }
  };

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-2xl max-h-[90vh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle className="flex items-center justify-between">
            <span>Return Request Details — {returnItem.returnId}</span>
            <Badge className={returnItem.statusColor}>
              {returnItem.status}
            </Badge>
          </DialogTitle>
          <DialogDescription>
            Supplier: {returnItem.supplier} • PO: {returnItem.poNumber}
          </DialogDescription>
        </DialogHeader>

        {/* Progress Indicator */}
        <div className="flex items-center justify-between px-4 py-4 bg-gray-50 rounded-lg">
          <div className="flex flex-col items-center gap-2 flex-1">
            <div className={`w-10 h-10 rounded-full flex items-center justify-center ${
              returnItem.currentStep >= 1 ? "bg-yellow-500 text-white" : "bg-gray-200 text-gray-400"
            }`}>
              <FileText className="w-5 h-5" />
            </div>
            <p className="text-xs text-center">Request</p>
          </div>
          <div className={`flex-1 h-1 ${
            returnItem.currentStep >= 2 ? "bg-blue-500" : "bg-gray-200"
          }`} />
          <div className="flex flex-col items-center gap-2 flex-1">
            <div className={`w-10 h-10 rounded-full flex items-center justify-center ${
              returnItem.currentStep >= 2 && returnItem.status !== "Rejected"
                ? "bg-blue-500 text-white" 
                : returnItem.status === "Rejected"
                ? "bg-red-500 text-white"
                : "bg-gray-200 text-gray-400"
            }`}>
              <AlertCircle className="w-5 h-5" />
            </div>
            <p className="text-xs text-center">Approval</p>
          </div>
          <div className={`flex-1 h-1 ${
            returnItem.currentStep >= 3 ? "bg-green-500" : "bg-gray-200"
          }`} />
          <div className="flex flex-col items-center gap-2 flex-1">
            <div className={`w-10 h-10 rounded-full flex items-center justify-center ${
              returnItem.currentStep >= 3 ? "bg-green-500 text-white" : "bg-gray-200 text-gray-400"
            }`}>
              <Package className="w-5 h-5" />
            </div>
            <p className="text-xs text-center">Returned</p>
          </div>
          <div className={`flex-1 h-1 ${
            returnItem.currentStep >= 4 ? "bg-green-600" : "bg-gray-200"
          }`} />
          <div className="flex flex-col items-center gap-2 flex-1">
            <div className={`w-10 h-10 rounded-full flex items-center justify-center ${
              returnItem.currentStep >= 4 ? "bg-green-600 text-white" : "bg-gray-200 text-gray-400"
            }`}>
              <Upload className="w-5 h-5" />
            </div>
            <p className="text-xs text-center">Credit Note</p>
          </div>
        </div>

        <Separator />

        {/* Return Information */}
        <div className="space-y-4">
          <h3>Return Information</h3>

          <div className="grid grid-cols-2 gap-4 p-4 bg-gray-50 rounded-lg">
            <div>
              <p className="text-sm text-gray-600 mb-1">Product</p>
              <p>{returnItem.product}</p>
            </div>
            <div>
              <p className="text-sm text-gray-600 mb-1">Quantity</p>
              <p>{returnItem.quantity}</p>
            </div>
            <div>
              <p className="text-sm text-gray-600 mb-1">Lot Number</p>
              <p>{returnItem.lotNumber}</p>
            </div>
            <div>
              <p className="text-sm text-gray-600 mb-1">Expiry Date</p>
              <p>{returnItem.expiryDate}</p>
            </div>
            <div className="col-span-2">
              <p className="text-sm text-gray-600 mb-1">Reason for Return</p>
              <p>{returnItem.reason}</p>
            </div>
            <div className="col-span-2">
              <p className="text-sm text-gray-600 mb-1">Condition Details</p>
              <p>{returnItem.condition}</p>
            </div>
          </div>
        </div>

        <Separator />

        {/* Request Details */}
        <div className="space-y-4">
          <h3>Request Details</h3>

          <div className="grid grid-cols-2 gap-4 p-4 bg-gray-50 rounded-lg">
            <div className="flex items-center gap-3">
              <User className="w-5 h-5 text-gray-600" />
              <div>
                <p className="text-sm text-gray-600">Requested By</p>
                <p>{returnItem.requestedBy}</p>
              </div>
            </div>
            <div className="flex items-center gap-3">
              <Calendar className="w-5 h-5 text-gray-600" />
              <div>
                <p className="text-sm text-gray-600">Request Date</p>
                <p>{returnItem.date}</p>
              </div>
            </div>
          </div>
        </div>

        {returnItem.status === "Rejected" && (
          <>
            <Separator />
            <Alert variant="destructive">
              <AlertCircle className="h-5 w-5" />
              <AlertDescription>
                This return request was rejected by the supplier. Reason: Insufficient evidence of defect. 
                Please review the documentation and resubmit if necessary.
              </AlertDescription>
            </Alert>
          </>
        )}

        {returnItem.status === "Credit Note Received" && (
          <>
            <Separator />
            <Alert className="border-green-500 bg-green-50">
              <Upload className="h-5 w-5 text-green-600" />
              <AlertDescription className="text-green-800">
                Credit note has been successfully uploaded and processed. Credit amount: $1,250.00
              </AlertDescription>
            </Alert>
          </>
        )}

        <Separator />

        {/* File Upload Section */}
        {(returnItem.status === "Returned" || returnItem.status === "Pending") && (
          <div className="space-y-4">
            <h3>Upload Documents</h3>
            <p className="text-sm text-gray-600">
              {returnItem.status === "Returned" 
                ? "Upload the credit note received from the supplier"
                : "Upload supporting documents (photos, quality reports, etc.)"}
            </p>

            <label
              htmlFor="upload-file"
              className="flex items-center justify-center w-full h-32 px-4 transition border-2 border-gray-300 border-dashed rounded-lg cursor-pointer hover:border-gray-400 hover:bg-gray-50"
            >
              <div className="flex flex-col items-center gap-2">
                <Upload className="w-8 h-8 text-gray-400" />
                <span className="text-sm text-gray-600">
                  {fileName || "Click to upload files"}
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

            {fileName && (
              <div className="flex items-center gap-2 p-3 bg-cyan-50 border border-cyan-200 rounded-lg">
                <FileText className="w-5 h-5 text-cyan-600" />
                <span className="text-sm text-cyan-800">{fileName}</span>
              </div>
            )}
          </div>
        )}

        {returnItem.status === "Credit Note Received" && (
          <div className="space-y-4">
            <h3>Uploaded Documents</h3>
            
            <div className="space-y-2">
              <div className="flex items-center justify-between p-3 bg-gray-50 border border-gray-200 rounded-lg">
                <div className="flex items-center gap-3">
                  <FileText className="w-5 h-5 text-gray-600" />
                  <div>
                    <p className="text-sm">credit_note_RET_2025_031.pdf</p>
                    <p className="text-xs text-gray-500">Uploaded on Nov 3, 2025</p>
                  </div>
                </div>
                <Button variant="ghost" size="sm" className="text-cyan-600 hover:text-cyan-700">
                  Download
                </Button>
              </div>
              
              <div className="flex items-center justify-between p-3 bg-gray-50 border border-gray-200 rounded-lg">
                <div className="flex items-center gap-3">
                  <FileText className="w-5 h-5 text-gray-600" />
                  <div>
                    <p className="text-sm">return_approval_letter.pdf</p>
                    <p className="text-xs text-gray-500">Uploaded on Nov 2, 2025</p>
                  </div>
                </div>
                <Button variant="ghost" size="sm" className="text-cyan-600 hover:text-cyan-700">
                  Download
                </Button>
              </div>
            </div>
          </div>
        )}

        <DialogFooter>
          <Button variant="outline" onClick={() => onOpenChange(false)}>
            Close
          </Button>
          {returnItem.status === "Returned" && (
            <Button className="bg-green-600 hover:bg-green-700 gap-2">
              <Upload className="w-4 h-4" />
              Upload Credit Note
            </Button>
          )}
          {returnItem.status === "Pending" && (
            <Button className="bg-blue-600 hover:bg-blue-700 gap-2">
              <Upload className="w-4 h-4" />
              Upload Supporting Documents
            </Button>
          )}
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
