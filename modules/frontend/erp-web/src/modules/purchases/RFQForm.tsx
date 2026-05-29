import { Send, Sparkles } from "lucide-react";
import { Card } from "./ui/card";
import { Button } from "./ui/button";
import { Input } from "./ui/input";
import { Label } from "./ui/label";
import Select from "react-select";
import { Calendar } from "./ui/calendar";
import {
  Popover,
  PopoverContent,
  PopoverTrigger,
} from "./ui/popover";
import { CalendarIcon, X } from "lucide-react";
import { useState } from "react";
import { useQuery } from "@tanstack/react-query";

import { productsApi } from "../inventory/lib/api/products";
import { supplierAPI } from "./services/api"; // From the purchases services

interface Option {
  value: number;
  label: string;
}

export function RFQForm() {
  const [selectedVendors, setSelectedVendors] = useState<Option[]>([]);
  const [selectedProduct, setSelectedProduct] = useState<Option | null>(null);
  const [deliveryDate, setDeliveryDate] = useState<Date>();

  const { data: suppliersLookup = [], isLoading: loadingSuppliers } = useQuery({
    queryKey: ['suppliersLookup'],
    queryFn: supplierAPI.getLookups,
  });

  const { data: productsLookup = [], isLoading: loadingProducts } = useQuery({
    queryKey: ['productsLookup'],
    queryFn: productsApi.getLookups,
  });

  const supplierOptions: Option[] = suppliersLookup.map(s => ({ value: s.id, label: s.name }));
  const productOptions: Option[] = productsLookup.map(p => ({ value: p.id, label: p.name }));

  const removeVendor = (vendorId: number) => {
    setSelectedVendors(selectedVendors.filter((v) => v.value !== vendorId));
  };

  return (
    <Card className="p-6 shadow-sm mb-8">
      <h3 className="mb-6 text-lg font-semibold">Create New RFQ</h3>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 mb-6">
        {/* Product Name */}
        <div>
          <Label htmlFor="product-name">Product</Label>
          <div className="mt-2">
            <Select
              id="product-name"
              options={productOptions}
              value={selectedProduct}
              onChange={(val) => setSelectedProduct(val as Option)}
              isLoading={loadingProducts}
              placeholder="Search or select product..."
              className="react-select-container"
              classNamePrefix="react-select"
            />
          </div>
        </div>

        {/* Quantity */}
        <div>
          <Label htmlFor="quantity">Quantity</Label>
          <Input
            id="quantity"
            type="number"
            placeholder="Enter quantity"
            className="mt-2"
            defaultValue="1000"
          />
        </div>

        {/* Unit */}
        <div>
          <Label htmlFor="unit">Unit</Label>
          <div className="mt-2">
            <Select
              id="unit"
              options={[
                { value: "box", label: "Box" },
                { value: "pack", label: "Pack" },
                { value: "bottle", label: "Bottle" },
                { value: "strip", label: "Strip" },
                { value: "vial", label: "Vial" },
              ]}
              defaultValue={{ value: "box", label: "Box" }}
              className="react-select-container"
              classNamePrefix="react-select"
            />
          </div>
        </div>

        {/* Vendors */}
        <div>
          <Label htmlFor="vendors">Vendors</Label>
          <div className="mt-2 space-y-3">
            {/* Selected Vendors as Chips */}
            {selectedVendors.length > 0 && (
              <div className="flex flex-wrap gap-2">
                {selectedVendors.map((vendor) => (
                  <div
                    key={vendor.value}
                    className="inline-flex items-center gap-2 px-3 py-1.5 bg-cyan-100 text-cyan-700 rounded-full text-sm"
                  >
                    <span>{vendor.label}</span>
                    <button
                      onClick={() => removeVendor(vendor.value)}
                      className="hover:bg-cyan-200 rounded-full p-0.5 transition-colors"
                    >
                      <X className="w-3 h-3" />
                    </button>
                  </div>
                ))}
              </div>
            )}
            
            {/* Vendor Selector */}
            <Select
              id="vendors"
              options={supplierOptions.filter(opt => !selectedVendors.find(v => v.value === opt.value))}
              value={null}
              onChange={(val) => {
                if (val) {
                  setSelectedVendors([...selectedVendors, val as Option]);
                }
              }}
              isLoading={loadingSuppliers}
              placeholder="Select vendors..."
              className="react-select-container"
              classNamePrefix="react-select"
            />
          </div>
        </div>

        {/* Expected Delivery Date */}
        <div className="lg:col-span-2">
          <Label htmlFor="delivery-date">Expected Delivery Date</Label>
          <Popover>
            <PopoverTrigger asChild>
              <Button
                variant="outline"
                className="w-full lg:w-64 justify-start mt-2"
              >
                <CalendarIcon className="mr-2 h-4 w-4" />
                {deliveryDate ? (
                  deliveryDate.toLocaleDateString("en-US", {
                    month: "short",
                    day: "numeric",
                    year: "numeric",
                  })
                ) : (
                  <span className="text-gray-500">Pick a date</span>
                )}
              </Button>
            </PopoverTrigger>
            <PopoverContent className="w-auto p-0" align="start">
              <Calendar
                mode="single"
                selected={deliveryDate}
                onSelect={setDeliveryDate}
                initialFocus
              />
            </PopoverContent>
          </Popover>
        </div>
      </div>

      {/* Action Buttons */}
      <div className="flex gap-4 pt-4 border-t border-gray-200">
        <Button className="bg-blue-600 hover:bg-blue-700 gap-2">
          <Send className="w-4 h-4" />
          Send RFQ
        </Button>
        <Button variant="outline" className="gap-2">
          <Sparkles className="w-4 h-4" />
          AI Compare Quotations
        </Button>
      </div>
    </Card>
  );
}
