import { Bell, Search, User, LogOut } from 'lucide-react';
import { useState, useEffect, useRef } from 'react';
import { useLogout } from '../../auth/useLogout';

export function TopNav() {
  const logout = useLogout();
  const [showNotifications, setShowNotifications] = useState(false);
  const notificationRef = useRef<HTMLDivElement>(null);

  // Close dropdown when clicking outside
  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      if (notificationRef.current && !notificationRef.current.contains(event.target as Node)) {
        setShowNotifications(false);
      }
    };

    if (showNotifications) {
      document.addEventListener('mousedown', handleClickOutside);
    }

    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
    };
  }, [showNotifications]);

  const notifications = [
    {
      id: 1,
      title: 'طلب تجديد جديد',
      message: 'تم إنشاء طلب تجديد REQ-2405 من فرع المعادي',
      time: 'منذ 5 دقائق',
      unread: true,
      type: 'info'
    },
    {
      id: 2,
      title: 'تنبيه مخزون',
      message: 'مخزون بانادول أقراص أقل من الحد الأدنى في فرع المهندسين',
      time: 'منذ 15 دقيقة',
      unread: true,
      type: 'warning'
    },
    {
      id: 3,
      title: 'أمر شراء معتمد',
      message: 'تمت الموافقة على أمر الشراء PO-2024-156',
      time: 'منذ ساعة',
      unread: false,
      type: 'success'
    },
    {
      id: 4,
      title: 'تأخير في التسليم',
      message: 'طلب REQ-2404 متأخر عن الموعد المتوقع',
      time: 'منذ ساعتين',
      unread: false,
      type: 'error'
    },
  ];

  const unreadCount = notifications.filter(n => n.unread).length;

  const getNotificationColor = (type: string) => {
    switch (type) {
      case 'info': return 'bg-blue-50 border-blue-200';
      case 'warning': return 'bg-yellow-50 border-yellow-200';
      case 'success': return 'bg-green-50 border-green-200';
      case 'error': return 'bg-red-50 border-red-200';
      default: return 'bg-gray-50 border-gray-200';
    }
  };

  return (
    <div className="bg-white border-b border-gray-200 px-6 py-4 shadow-sm">
      <div className="flex items-center justify-between">
        <div className="flex-1 max-w-md">
          <div className="relative">
            <Search className="absolute right-3 top-1/2 transform -translate-y-1/2 text-gray-400 w-5 h-5" />
            <input
              type="text"
              placeholder="ابحث في النظام..."
              className="w-full pr-10 pl-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
            />
          </div>
        </div>

        <div className="flex items-center gap-4">
          <div className="relative">
            <button 
              onClick={() => setShowNotifications(!showNotifications)}
              className="relative p-2 text-gray-600 hover:bg-gray-100 rounded-lg transition-colors"
            >
              <Bell className="w-5 h-5" />
              {unreadCount > 0 && (
                <span className="absolute top-1 right-1 w-5 h-5 bg-red-500 rounded-full text-white text-xs flex items-center justify-center">
                  {unreadCount}
                </span>
              )}
            </button>

            {/* Notifications Dropdown */}
            {showNotifications && (
              <div className="absolute left-0 mt-2 w-96 bg-white rounded-xl shadow-2xl border border-gray-200 z-50 max-h-[500px] overflow-hidden" ref={notificationRef}>
                <div className="p-4 border-b border-gray-200 flex items-center justify-between">
                  <h3 className="font-medium text-gray-900">الإشعارات</h3>
                  {unreadCount > 0 && (
                    <span className="text-xs text-blue-600 bg-blue-50 px-2 py-1 rounded-full">
                      {unreadCount} جديد
                    </span>
                  )}
                </div>
                <div className="max-h-[400px] overflow-y-auto">
                  {notifications.map((notification) => (
                    <div
                      key={notification.id}
                      className={`p-4 border-b border-gray-100 hover:bg-gray-50 transition-colors cursor-pointer ${
                        notification.unread ? 'bg-blue-50' : ''
                      }`}
                    >
                      <div className="flex items-start gap-3">
                        <div className={`w-2 h-2 rounded-full mt-2 flex-shrink-0 ${
                          notification.type === 'info' ? 'bg-blue-500' :
                          notification.type === 'warning' ? 'bg-yellow-500' :
                          notification.type === 'success' ? 'bg-green-500' :
                          'bg-red-500'
                        }`}></div>
                        <div className="flex-1">
                          <div className="font-medium text-gray-900 mb-1">{notification.title}</div>
                          <div className="text-sm text-gray-600 mb-2">{notification.message}</div>
                          <div className="text-xs text-gray-500">{notification.time}</div>
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
                <div className="p-3 border-t border-gray-200 text-center">
                  <button className="text-sm text-blue-600 hover:text-blue-700 font-medium">
                    عرض جميع الإشعارات
                  </button>
                </div>
              </div>
            )}
          </div>

          <div className="flex items-center gap-6 pr-4 border-r border-gray-200">
            <div className="flex items-center gap-3">
              <div className="text-right">
                <div className="font-medium text-gray-900">أحمد محمود</div>
                <div className="text-sm text-gray-500">مسؤول المشتريات</div>
              </div>
              <div className="w-10 h-10 bg-blue-600 rounded-full flex items-center justify-center">
                <User className="w-6 h-6 text-white" />
              </div>
            </div>

            <button
              onClick={logout}
              className="group flex items-center gap-2 px-4 py-2 rounded-lg border border-transparent hover:border-blue-200 hover:bg-blue-50 text-slate-600 hover:text-blue-700 transition-all duration-200 focus:outline-none focus:ring-2 focus:ring-blue-500 focus:ring-offset-1"
              aria-label="Logout"
            >
              <LogOut className="w-5 h-5 transition-transform group-hover:-translate-x-1" />
              <span className="font-semibold text-sm">تسجيل الخروج</span>
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}