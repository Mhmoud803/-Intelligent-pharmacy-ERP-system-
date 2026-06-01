import { Eye, UserPlus, Loader2, AlertCircle, Search } from "lucide-react";
import { Card } from "./ui/card";
import { Badge } from "./ui/badge";
import { Button } from "./ui/button";
import { Input } from "./ui/input";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "./ui/table";
import { SupplierDetailsSheet } from "./SupplierDetailsSheet";
import { AddSupplierDialog } from "./AddSupplierDialog";
import { useState, useEffect } from "react";
import { supplierAPI, Supplier as APISupplier } from "../services/api";
import { toast } from "sonner";

interface Supplier {
  id: string;
  name: string;
  contact: string;
  email: string;
  phone: string;
  address: string;
  avgLeadTime: string;
  performanceScore: number;
  status: string;
  statusColor: string;
  onTimeDelivery: number;
  rejectionRate: number;
  totalOrders: number;
  activeOrders: number;
  suppliedItems: {
    product: string;
    category: string;
    lastOrderDate: string;
    avgPrice: string;
  }[];
  performanceHistory: {
    month: string;
    score: number;
  }[];
}

export function SuppliersTable() {
  const [selectedSupplier, setSelectedSupplier] = useState<Supplier | null>(null);
  const [sheetOpen, setSheetOpen] = useState(false);
  const [addDialogOpen, setAddDialogOpen] = useState(false);
  const [suppliers, setSuppliers] = useState<Supplier[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [searchName, setSearchName] = useState("");
  const [searchPhone, setSearchPhone] = useState("");

  // Fetch suppliers from API
  useEffect(() => {
    fetchSuppliers();
  }, []);

  const fetchSuppliers = async () => {
    try {
      setLoading(true);
      setError(null);
      const data = await supplierAPI.getAll();
      // Map API data to frontend format
      const mappedSuppliers = data.map((apiSupplier: any) => mapAPIToFrontend(apiSupplier));
      setSuppliers(mappedSuppliers);
    } catch (err: any) {
      setError(err?.error || "Failed to fetch suppliers");
      toast.error("Error loading suppliers");
      console.error("Error fetching suppliers:", err);
    } finally {
      setLoading(false);
    }
  };

  const handleSearch = async () => {
    try {
      setLoading(true);
      setError(null);
      const data = await supplierAPI.search(
        searchName || undefined,
        searchPhone || undefined
      );
      const mappedSuppliers = data.map((apiSupplier: any) => mapAPIToFrontend(apiSupplier));
      setSuppliers(mappedSuppliers);
    } catch (err: any) {
      setError(err?.error || "Failed to search suppliers");
      toast.error("Error searching suppliers");
      console.error("Error searching suppliers:", err);
    } finally {
      setLoading(false);
    }
  };

  const handleClearSearch = () => {
    setSearchName("");
    setSearchPhone("");
    fetchSuppliers();
  };

  // Map backend API format to frontend format
  const mapAPIToFrontend = (apiSupplier: APISupplier): Supplier => {
    // Calculate performance score from rating (0-5 scale to 0-100)
    const performanceScore = apiSupplier.rating 
      ? Math.round((apiSupplier.rating / 5) * 100) 
      : 85; // Default if no rating

    // Determine status color
    const statusColor = apiSupplier.activeStatus === 'ACTIVE'
      ? "bg-green-100 text-green-700 hover:bg-green-100"
      : "bg-gray-100 text-gray-700 hover:bg-gray-100";

    return {
      id: `SUP-${String(apiSupplier.supplierId).padStart(3, '0')}`,
      name: apiSupplier.supplierName,
      contact: apiSupplier.supplierName, // Using name as contact for now
      email: apiSupplier.supplierEmail,
      phone: apiSupplier.supplierPhone || "N/A",
      address: `${apiSupplier.country}`, // Simplified address
      avgLeadTime: "5 days", // Default value, not in backend
      performanceScore,
      status: apiSupplier.activeStatus === 'ACTIVE' ? 'Active' : 'Inactive',
      statusColor,
      onTimeDelivery: 90, // Default value, not in backend
      rejectionRate: 2.5, // Default value, not in backend
      totalOrders: 0, // Default value, not in backend
      activeOrders: 0, // Default value, not in backend
      suppliedItems: [], // Default empty array
      performanceHistory: [
        { month: "May", score: performanceScore - 5 },
        { month: "Jun", score: performanceScore - 3 },
        { month: "Jul", score: performanceScore - 2 },
        { month: "Aug", score: performanceScore - 1 },
        { month: "Sep", score: performanceScore },
        { month: "Oct", score: performanceScore },
      ],
    };
  };

  const handleViewSupplier = (supplier: Supplier) => {
    setSelectedSupplier(supplier);
    setSheetOpen(true);
  };

  const getScoreColor = (score: number) => {
    if (score >= 90) return "text-green-600";
    if (score >= 80) return "text-blue-600";
    if (score >= 70) return "text-yellow-600";
    return "text-red-600";
  };

  if (loading && suppliers.length === 0) {
    return (
      <Card className="shadow-sm p-12">
        <div className="flex flex-col items-center justify-center gap-4">
          <Loader2 className="w-8 h-8 animate-spin text-blue-600" />
          <p className="text-gray-600">Loading suppliers...</p>
        </div>
      </Card>
    );
  }

  if (error && suppliers.length === 0) {
    return (
      <Card className="shadow-sm p-12">
        <div className="flex flex-col items-center justify-center gap-4">
          <AlertCircle className="w-8 h-8 text-red-600" />
          <p className="text-red-600">{error}</p>
          <Button onClick={fetchSuppliers} variant="outline">
            Retry
          </Button>
        </div>
      </Card>
    );
  }

  return (
    <>
      <Card className="shadow-sm">
        <div className="p-6 border-b border-gray-200">
          <div className="flex items-center justify-between mb-4">
            <h3>All Suppliers</h3>
            <Button 
              className="bg-blue-600 hover:bg-blue-700 gap-2"
              onClick={() => setAddDialogOpen(true)}
            >
              <UserPlus className="w-4 h-4" />
              Add Supplier
            </Button>
          </div>

          {/* Search Section */}
          <div className="flex gap-2 mb-4">
            <div className="flex-1 relative">
              <Search className="absolute left-3 top-1/2 transform -translate-y-1/2 w-4 h-4 text-gray-400" />
              <Input
                placeholder="Search by name..."
                value={searchName}
                onChange={(e) => setSearchName(e.target.value)}
                className="pl-10"
                onKeyPress={(e) => e.key === 'Enter' && handleSearch()}
              />
            </div>
            <div className="flex-1 relative">
              <Input
                placeholder="Search by phone..."
                value={searchPhone}
                onChange={(e) => setSearchPhone(e.target.value)}
                onKeyPress={(e) => e.key === 'Enter' && handleSearch()}
              />
            </div>
            <Button onClick={handleSearch} disabled={loading}>
              {loading ? <Loader2 className="w-4 h-4 animate-spin" /> : "Search"}
            </Button>
            {(searchName || searchPhone) && (
              <Button onClick={handleClearSearch} variant="outline">
                Clear
              </Button>
            )}
          </div>
        </div>

        {loading && suppliers.length > 0 && (
          <div className="p-4 text-center">
            <Loader2 className="w-5 h-5 animate-spin text-blue-600 mx-auto" />
          </div>
        )}

        <div className="overflow-x-auto">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Supplier Name</TableHead>
                <TableHead>Contact</TableHead>
                <TableHead>Avg Lead Time</TableHead>
                <TableHead className="text-center">Performance Score</TableHead>
                <TableHead className="text-center">Status</TableHead>
                <TableHead className="text-center">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {suppliers.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6} className="text-center py-8 text-gray-500">
                    No suppliers found
                  </TableCell>
                </TableRow>
              ) : (
                suppliers.map((supplier) => (
                  <TableRow
                    key={supplier.id}
                    className="hover:bg-gray-50 transition-colors hover:shadow-sm cursor-pointer"
                    onClick={() => handleViewSupplier(supplier)}
                  >
                    <TableCell>
                      <div>
                        <p className="text-cyan-600">{supplier.name}</p>
                        <p className="text-sm text-gray-500">{supplier.id}</p>
                      </div>
                    </TableCell>
                    <TableCell>
                      <div>
                        <p>{supplier.contact}</p>
                        <p className="text-sm text-gray-500">{supplier.email}</p>
                      </div>
                    </TableCell>
                    <TableCell className="text-gray-600">{supplier.avgLeadTime}</TableCell>
                    <TableCell className="text-center">
                      <span className={getScoreColor(supplier.performanceScore)}>
                        {supplier.performanceScore}%
                      </span>
                    </TableCell>
                    <TableCell className="text-center">
                      <Badge className={supplier.statusColor}>
                        {supplier.status}
                      </Badge>
                    </TableCell>
                    <TableCell className="text-center">
                      <Button
                        variant="ghost"
                        size="sm"
                        className="gap-2 hover:bg-cyan-50 hover:text-cyan-600"
                        onClick={(e: any) => {
                          e.stopPropagation();
                          handleViewSupplier(supplier);
                        }}
                      >
                        <Eye className="w-4 h-4" />
                        View
                      </Button>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </div>

        <div className="p-6 border-t border-gray-200 flex justify-between items-center">
          <p className="text-sm text-gray-600">
            Showing {suppliers.length} suppliers
          </p>
          <div className="flex items-center gap-2">
            <Button variant="outline" size="sm">Previous</Button>
            <Button variant="outline" size="sm">Next</Button>
          </div>
        </div>
      </Card>

      {/* Supplier Details Sheet */}
      <SupplierDetailsSheet
        open={sheetOpen}
        onOpenChange={setSheetOpen}
        supplier={selectedSupplier}
      />

      {/* Add Supplier Dialog */}
      <AddSupplierDialog
        open={addDialogOpen}
        onOpenChange={setAddDialogOpen}
        onSuccess={fetchSuppliers}
      />
    </>
  );
}
