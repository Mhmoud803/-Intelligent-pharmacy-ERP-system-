import { Send, Sparkles } from "lucide-react";
import { Card } from "./ui/card";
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
import { Calendar } from "./ui/calendar";
import {
  Popover,
  PopoverContent,
  PopoverTrigger,
} from "./ui/popover";
import { CalendarIcon, X } from "lucide-react";
import { useState } from "react";

export function RFQForm() {
  const [selectedVendors, setSelectedVendors] = useState<string[]>(["MediSupply Co", "PharmaCare Inc"]);
  const [deliveryDate, setDeliveryDate] = useState<Date>();

  const availableVendors = [
    "MediSupply Co",
    "PharmaCare Inc",
    "HealthFirst Ltd",
    "Global Pharma",
    "MedCare Solutions",
  ];

  const removeVendor = (vendor: string) => {
    setSelectedVendors(selectedVendors.filter((v) => v !== vendor));
  };

  const addVendor = (vendor: string) => {
    if (!selectedVendors.includes(vendor)) {
      setSelectedVendors([...selectedVendors, vendor]);
    }
  };

  return (
    <Card className="p-6 shadow-sm mb-8">
      <h3 className="mb-6">Create New RFQ</h3>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 mb-6">
        {/* Product Name */}
        <div>
          <Label htmlFor="product-name">Product</Label>
          <Select>
            <SelectTrigger id="product-name" className="mt-2">
              <SelectValue placeholder="Search or select product..." />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="amoxicillin">Amoxicillin 500mg</SelectItem>
              <SelectItem value="paracetamol">Paracetamol 1g</SelectItem>
              <SelectItem value="ibuprofen">Ibuprofen 200mg</SelectItem>
              <SelectItem value="aspirin">Aspirin 75mg</SelectItem>
              <SelectItem value="omeprazole">Omeprazole 20mg</SelectItem>
            </SelectContent>
          </Select>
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
          <Select defaultValue="box">
            <SelectTrigger id="unit" className="mt-2">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="box">Box</SelectItem>
              <SelectItem value="pack">Pack</SelectItem>
              <SelectItem value="bottle">Bottle</SelectItem>
              <SelectItem value="strip">Strip</SelectItem>
              <SelectItem value="vial">Vial</SelectItem>
            </SelectContent>
          </Select>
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
                    key={vendor}
                    className="inline-flex items-center gap-2 px-3 py-1.5 bg-cyan-100 text-cyan-700 rounded-full"
                  >
                    <span>{vendor}</span>
                    <button
                      onClick={() => removeVendor(vendor)}
                      className="hover:bg-cyan-200 rounded-full p-0.5 transition-colors"
                    >
                      <X className="w-3 h-3" />
                    </button>
                  </div>
                ))}
              </div>
            )}
            
            {/* Vendor Selector */}
            <Select onValueChange={addVendor}>
              <SelectTrigger id="vendors">
                <SelectValue placeholder="Select vendors..." />
              </SelectTrigger>
              <SelectContent>
                {availableVendors
                  .filter((v) => !selectedVendors.includes(v))
                  .map((vendor) => (
                    <SelectItem key={vendor} value={vendor}>
                      {vendor}
                    </SelectItem>
                  ))}
              </SelectContent>
            </Select>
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
