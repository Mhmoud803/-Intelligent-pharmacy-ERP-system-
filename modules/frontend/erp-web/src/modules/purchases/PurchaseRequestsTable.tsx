import { Eye, ArrowRight } from "lucide-react";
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
import { RequestDetailsModal } from "./RequestDetailsModal";
import { useState } from "react";

interface PurchaseRequest {
  id: string;
  date: string;
  requestedBy: string;
  items: number;
  status: "Pending" | "Approved" | "Converted";
  statusColor: string;
}

export function PurchaseRequestsTable() {
  const [selectedRequest, setSelectedRequest] = useState<PurchaseRequest | null>(null);
  const [isModalOpen, setIsModalOpen] = useState(false);

  const requests: PurchaseRequest[] = [
    {
      id: "PR-1023",
      date: "Nov 4, 2025",
      requestedBy: "Main Warehouse",
      items: 12,
      status: "Pending",
      statusColor: "bg-yellow-100 text-yellow-700 hover:bg-yellow-100",
    },
    {
      id: "PR-1022",
      date: "Nov 3, 2025",
      requestedBy: "West Depot",
      items: 8,
      status: "Approved",
      statusColor: "bg-green-100 text-green-700 hover:bg-green-100",
    },
    {
      id: "PR-1021",
      date: "Nov 2, 2025",
      requestedBy: "Central Storage",
      items: 15,
      status: "Converted",
      statusColor: "bg-blue-100 text-blue-700 hover:bg-blue-100",
    },
    {
      id: "PR-1020",
      date: "Nov 1, 2025",
      requestedBy: "East Branch",
      items: 6,
      status: "Pending",
      statusColor: "bg-yellow-100 text-yellow-700 hover:bg-yellow-100",
    },
    {
      id: "PR-1019",
      date: "Oct 31, 2025",
      requestedBy: "Main Warehouse",
      items: 20,
      status: "Approved",
      statusColor: "bg-green-100 text-green-700 hover:bg-green-100",
    },
    {
      id: "PR-1018",
      date: "Oct 30, 2025",
      requestedBy: "South Depot",
      items: 9,
      status: "Converted",
      statusColor: "bg-blue-100 text-blue-700 hover:bg-blue-100",
    },
    {
      id: "PR-1017",
      date: "Oct 29, 2025",
      requestedBy: "West Depot",
      items: 14,
      status: "Pending",
      statusColor: "bg-yellow-100 text-yellow-700 hover:bg-yellow-100",
    },
    {
      id: "PR-1016",
      date: "Oct 28, 2025",
      requestedBy: "Central Storage",
      items: 11,
      status: "Approved",
      statusColor: "bg-green-100 text-green-700 hover:bg-green-100",
    },
  ];

  const handleReviewClick = (request: PurchaseRequest) => {
    setSelectedRequest(request);
    setIsModalOpen(true);
  };

  const handleConvertClick = (requestId: string) => {
    alert(`Converting ${requestId} to RFQ...`);
    // In a real app, this would navigate to the RFQ page with prefilled data
  };

  return (
    <>
      <Card className="shadow-sm">
        <div className="p-6 border-b border-gray-200">
          <h3>Incoming Requests from Inventory</h3>
        </div>

        <div className="overflow-x-auto">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Request ID</TableHead>
                <TableHead>Request Date</TableHead>
                <TableHead>Requested By</TableHead>
                <TableHead className="text-center">Items</TableHead>
                <TableHead className="text-center">Status</TableHead>
                <TableHead className="text-center">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {requests.map((request) => (
                <TableRow 
                  key={request.id} 
                  className="hover:bg-gray-50 transition-colors hover:shadow-sm"
                >
                  <TableCell className="text-cyan-600">
                    {request.id}
                  </TableCell>
                  <TableCell className="text-gray-600">{request.date}</TableCell>
                  <TableCell>{request.requestedBy}</TableCell>
                  <TableCell className="text-center">{request.items}</TableCell>
                  <TableCell className="text-center">
                    <Badge className={request.statusColor}>
                      {request.status}
                    </Badge>
                  </TableCell>
                  <TableCell className="text-center">
                    <div className="flex items-center justify-center gap-2">
                      {request.status === "Pending" ? (
                        <>
                          <Button
                            variant="outline"
                            size="sm"
                            className="gap-2 hover:bg-blue-50 hover:text-blue-600 hover:border-blue-300"
                            onClick={() => handleReviewClick(request)}
                          >
                            <Eye className="w-4 h-4" />
                            Review
                          </Button>
                          <Button
                            variant="default"
                            size="sm"
                            className="gap-2 bg-blue-600 hover:bg-blue-700"
                            onClick={() => handleConvertClick(request.id)}
                          >
                            <ArrowRight className="w-4 h-4" />
                            Convert
                          </Button>
                        </>
                      ) : (
                        <Button
                          variant="ghost"
                          size="sm"
                          className="gap-2 hover:bg-cyan-50 hover:text-cyan-600"
                          onClick={() => handleReviewClick(request)}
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
            Showing {requests.length} requests
          </p>
          <button className="flex items-center gap-2 text-cyan-600 hover:text-cyan-700 transition-colors">
            <span>View All Requests</span>
            <ArrowRight className="w-4 h-4" />
          </button>
        </div>
      </Card>

      {selectedRequest && (
        <RequestDetailsModal
          request={selectedRequest}
          isOpen={isModalOpen}
          onClose={() => setIsModalOpen(false)}
          onApprove={() => {
            alert(`Approving ${selectedRequest.id}...`);
            setIsModalOpen(false);
          }}
          onConvert={() => {
            alert(`Converting ${selectedRequest.id} to RFQ...`);
            setIsModalOpen(false);
          }}
        />
      )}
    </>
  );
}
