import React from 'react';
import { useAuth } from '../../modules/auth/AuthContext';
import { LogOut, User } from 'lucide-react';

interface TopNavProps {
  title?: string;
}

export default function TopNav({ title = 'نظام ERP الصيدلية' }: TopNavProps) {
  const { username, logout } = useAuth();

  return (
    <header className="bg-white border-b border-gray-200 px-6 py-4 flex items-center justify-between sticky top-0 z-50">
      <div className="flex items-center gap-4">
        <h1 className="text-xl font-bold text-slate-800">{title}</h1>
      </div>
      
      <div className="flex items-center gap-6">
        <div className="flex items-center gap-3">
          <div className="text-left" dir="ltr">
            <p className="text-sm text-gray-500 font-medium">Welcome,</p>
            <p className="font-bold text-slate-800">{username || 'User'}</p>
          </div>
          <div className="w-10 h-10 rounded-full bg-blue-600 flex items-center justify-center text-white shadow-sm">
            {username ? username.charAt(0).toUpperCase() : <User className="w-5 h-5" />}
          </div>
        </div>

        {/* Global Logout Button */}
        <button
          onClick={logout}
          className="group flex items-center gap-2 px-4 py-2 rounded-lg border border-transparent hover:border-red-200 hover:bg-red-50 text-slate-600 hover:text-red-600 transition-all duration-200 focus:outline-none focus:ring-2 focus:ring-red-500 focus:ring-offset-1"
          aria-label="Logout"
        >
          <LogOut className="w-5 h-5 transition-transform group-hover:-translate-x-1" />
          <span className="font-semibold text-sm">تسجيل الخروج</span>
        </button>
      </div>
    </header>
  );
}
