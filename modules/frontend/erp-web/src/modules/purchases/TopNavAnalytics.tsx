import { Calendar, Globe, ChevronDown } from "lucide-react";
import { Button } from "./ui/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from "./ui/dropdown-menu";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "./ui/select";
import { Avatar, AvatarFallback } from "./ui/avatar";

export function TopNavAnalytics() {
  const currentDate = new Date().toLocaleDateString("en-US", {
    weekday: "long",
    year: "numeric",
    month: "long",
    day: "numeric",
  });

  return (
    <header className="bg-white border-b border-gray-200 px-6 lg:px-8 py-4">
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-4 text-gray-600">
          <Calendar className="w-5 h-5" />
          <span>{currentDate}</span>
        </div>

        <div className="flex items-center gap-4">
          {/* Time Period Filter */}
          <Select defaultValue="last-30">
            <SelectTrigger className="w-40">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="last-7">Last 7 Days</SelectItem>
              <SelectItem value="last-30">Last 30 Days</SelectItem>
              <SelectItem value="last-90">Last 90 Days</SelectItem>
              <SelectItem value="last-180">Last 6 Months</SelectItem>
              <SelectItem value="last-365">Last Year</SelectItem>
              <SelectItem value="custom">Custom Range</SelectItem>
            </SelectContent>
          </Select>

          {/* Supplier Filter */}
          <Select defaultValue="all-suppliers">
            <SelectTrigger className="w-40">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="all-suppliers">All Suppliers</SelectItem>
              <SelectItem value="medisupply">MediSupply Co</SelectItem>
              <SelectItem value="pharmacare">PharmaCare Inc</SelectItem>
              <SelectItem value="healthfirst">HealthFirst Ltd</SelectItem>
              <SelectItem value="global">Global Pharma</SelectItem>
            </SelectContent>
          </Select>

          {/* Product Category Filter */}
          <Select defaultValue="all-categories">
            <SelectTrigger className="w-44">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="all-categories">All Categories</SelectItem>
              <SelectItem value="antibiotics">Antibiotics</SelectItem>
              <SelectItem value="analgesics">Analgesics</SelectItem>
              <SelectItem value="cardiovascular">Cardiovascular</SelectItem>
              <SelectItem value="diabetes">Diabetes</SelectItem>
              <SelectItem value="gastrointestinal">Gastrointestinal</SelectItem>
            </SelectContent>
          </Select>

          {/* Language Selector */}
          <DropdownMenu>
            <DropdownMenuTrigger asChild>
              <Button variant="ghost" size="sm" className="gap-2">
                <Globe className="w-4 h-4" />
                <span>EN</span>
                <ChevronDown className="w-4 h-4" />
              </Button>
            </DropdownMenuTrigger>
            <DropdownMenuContent align="end">
              <DropdownMenuItem>English</DropdownMenuItem>
              <DropdownMenuItem>Spanish</DropdownMenuItem>
              <DropdownMenuItem>French</DropdownMenuItem>
            </DropdownMenuContent>
          </DropdownMenu>

          {/* User Info */}
          <div className="flex items-center gap-3 pl-4 border-l border-gray-200">
            <div className="text-right">
              <p className="text-sm">Welcome back,</p>
              <p className="text-sm text-cyan-600">Sarah Johnson</p>
            </div>
            <Avatar>
              <AvatarFallback className="bg-cyan-500 text-white">SJ</AvatarFallback>
            </Avatar>
          </div>
        </div>
      </div>
    </header>
  );
}
