import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { useNavigate } from 'react-router-dom';
import { toast } from 'sonner';
import {
  UserPlus, ArrowRight, Loader2, Eye, EyeOff, ShieldCheck,
} from 'lucide-react';
import { employeeApi, CreateEmployeeRequest, RoleType } from '../api/employeeApi';
import { locationsApi } from '../../inventory/lib/api/locations';
import type { Location } from '../../inventory/lib/api/types';

// ── Form Data Type ─────────────────────────────────────────────────

interface FormData {
  fullName: string;
  email: string;
  plainTextPassword: string;
  role: RoleType;
  locationId: string;
}

// ── Role Display Labels ────────────────────────────────────────────

const ROLE_OPTIONS: { value: RoleType; label: string }[] = [
  { value: 'ROLE_ADMIN', label: 'مدير النظام (Admin)' },
  { value: 'ROLE_GENERAL_MANAGER', label: 'المدير العام' },
  { value: 'ROLE_INVENTORY_MANAGER', label: 'مدير المخزون' },
  { value: 'ROLE_WAREHOUSE_CLERK', label: 'موظف المستودع' },
  { value: 'ROLE_PURCHASES_OFFICER', label: 'مسؤول المشتريات' },
  { value: 'ROLE_PHARMACIST', label: 'صيدلاني' },
  { value: 'ROLE_FINANCIAL_MANAGER', label: 'المدير المالي' },
];

// ── Component ──────────────────────────────────────────────────────

export default function AssignEmployee() {
  const navigate = useNavigate();
  const [locations, setLocations] = useState<Location[]>([]);
  const [locationsLoading, setLocationsLoading] = useState(true);
  const [showPassword, setShowPassword] = useState(false);

  const {
    register,
    handleSubmit,
    reset,
    watch,
    formState: { errors, isSubmitting },
  } = useForm<FormData>({
    defaultValues: {
      fullName: '',
      email: '',
      plainTextPassword: '',
      role: '' as RoleType,
      locationId: '',
    },
  });

  // Load locations once on mount
  useEffect(() => {
    locationsApi
      .getAll()
      .then((data) => setLocations(data ?? []))
      .catch(() => toast.error('فشل تحميل المواقع'))
      .finally(() => setLocationsLoading(false));
  }, []);

  const selectedRole = watch('role');

  const isGlobalRole = [
    'ROLE_ADMIN',
    'ROLE_GENERAL_MANAGER',
    'ROLE_FINANCIAL_MANAGER',
    'ROLE_PURCHASES_OFFICER',
  ].includes(selectedRole);

  const filteredLocations = locations.filter((loc) => {
    if (isGlobalRole) return false;
    
    const locType = loc.locationType?.toLowerCase() || '';
    if (selectedRole === 'ROLE_WAREHOUSE_CLERK') {
      return locType === 'warehouse';
    }
    if (selectedRole === 'ROLE_PHARMACIST' || selectedRole === 'ROLE_CASHIER' || selectedRole === 'ROLE_INVENTORY_MANAGER') {
      return locType === 'pharmacy' || locType === 'branch' || locType === 'inventory';
    }
    // For INVENTORY_MANAGER or others, show all
    return true;
  });

  const onSubmit = async (formData: FormData) => {
    try {
      const payload: CreateEmployeeRequest = {
        fullName: formData.fullName.trim(),
        email: formData.email.trim().toLowerCase(),
        plainTextPassword: formData.plainTextPassword,
        role: formData.role,
        locationId: isGlobalRole ? undefined : formData.locationId,
      };

      const result = await employeeApi.create(payload);

      toast.success(`تم تسجيل الموظف "${result.fullName}" بنجاح!`, {
        description: `الدور: ${result.role} | الموقع: ${result.locationName}`,
      });

      reset();
    } catch (err: any) {
      const status = err?.response?.status ?? err?.status;
      const serverMsg = err?.response?.data?.message ?? err?.message ?? '';

      if (status === 403) {
        toast.error('غير مسموح لك بهذه العملية', {
          description: 'يجب أن تمتلك صلاحية ADMIN أو GENERAL_MANAGER.',
        });
      } else if (status === 409 || status === 400) {
        toast.error('البريد الإلكتروني مستخدم مسبقاً', {
          description: serverMsg || 'جرّب بريداً إلكترونياً مختلفاً.',
        });
      } else {
        toast.error('حدث خطأ أثناء التسجيل', {
          description: serverMsg || 'يرجى المحاولة مرة أخرى.',
        });
      }
    }
  };

  return (
    <div className="min-h-screen bg-gradient-to-br from-slate-50 via-white to-indigo-50 flex items-start justify-center px-4 py-10" dir="rtl">
      <div className="w-full max-w-2xl">

        {/* Header */}
        <div className="mb-8">
          <button
            type="button"
            onClick={() => navigate('/portal')}
            className="inline-flex items-center gap-2 text-sm text-slate-500 hover:text-slate-800 transition-colors mb-6 group"
          >
            <ArrowRight className="w-4 h-4 group-hover:translate-x-1 transition-transform" />
            العودة إلى بوابة الوحدات
          </button>
          <div className="flex items-center gap-4">
            <div className="flex items-center justify-center w-14 h-14 bg-gradient-to-br from-indigo-500 to-purple-600 rounded-2xl shadow-lg shadow-indigo-200">
              <UserPlus className="w-7 h-7 text-white" />
            </div>
            <div>
              <h1 className="text-3xl font-extrabold text-slate-900 tracking-tight">تسجيل موظف جديد</h1>
              <p className="text-slate-500 mt-1 text-sm">إنشاء حساب وصلاحيات للموظف في النظام</p>
            </div>
          </div>
        </div>

        {/* Card */}
        <div className="bg-white rounded-3xl shadow-xl shadow-slate-200/60 border border-slate-100 overflow-hidden">

          {/* Security Badge */}
          <div className="bg-gradient-to-r from-indigo-600 to-purple-600 px-8 py-4 flex items-center gap-3">
            <ShieldCheck className="w-5 h-5 text-indigo-200" />
            <p className="text-sm text-indigo-100">
              هذه الصفحة محمية — متاحة لـ <strong className="text-white">ADMIN</strong> و <strong className="text-white">GENERAL_MANAGER</strong> فقط
            </p>
          </div>

          <form onSubmit={handleSubmit(onSubmit)} className="p-8 space-y-6" noValidate>

            {/* Full Name */}
            <div className="space-y-1.5">
              <label htmlFor="fullName" className="block text-sm font-semibold text-slate-700">
                الاسم الكامل <span className="text-red-500">*</span>
              </label>
              <input
                id="fullName"
                type="text"
                placeholder="مثال: محمد أحمد علي"
                {...register('fullName', {
                  required: 'الاسم الكامل مطلوب',
                  minLength: { value: 3, message: 'الاسم يجب أن يكون 3 أحرف على الأقل' },
                })}
                className={`w-full rounded-xl border px-4 py-3 text-slate-900 placeholder-slate-400 text-sm transition-all focus:outline-none focus:ring-2 focus:ring-indigo-400 focus:border-transparent ${
                  errors.fullName ? 'border-red-400 bg-red-50' : 'border-slate-200 bg-slate-50 hover:bg-white'
                }`}
              />
              {errors.fullName && (
                <p className="text-xs text-red-500 mt-1">{errors.fullName.message}</p>
              )}
            </div>

            {/* Email */}
            <div className="space-y-1.5">
              <label htmlFor="email" className="block text-sm font-semibold text-slate-700">
                البريد الإلكتروني <span className="text-red-500">*</span>
              </label>
              <input
                id="email"
                type="email"
                dir="ltr"
                placeholder="employee@pharmacy.com"
                {...register('email', {
                  required: 'البريد الإلكتروني مطلوب',
                  pattern: {
                    value: /^[^\s@]+@[^\s@]+\.[^\s@]+$/,
                    message: 'صيغة البريد الإلكتروني غير صحيحة',
                  },
                })}
                className={`w-full rounded-xl border px-4 py-3 text-slate-900 placeholder-slate-400 text-sm transition-all focus:outline-none focus:ring-2 focus:ring-indigo-400 focus:border-transparent ${
                  errors.email ? 'border-red-400 bg-red-50' : 'border-slate-200 bg-slate-50 hover:bg-white'
                }`}
              />
              {errors.email && (
                <p className="text-xs text-red-500 mt-1">{errors.email.message}</p>
              )}
            </div>

            {/* Password */}
            <div className="space-y-1.5">
              <label htmlFor="plainTextPassword" className="block text-sm font-semibold text-slate-700">
                كلمة المرور <span className="text-red-500">*</span>
              </label>
              <div className="relative">
                <input
                  id="plainTextPassword"
                  type={showPassword ? 'text' : 'password'}
                  dir="ltr"
                  placeholder="8 أحرف على الأقل"
                  {...register('plainTextPassword', {
                    required: 'كلمة المرور مطلوبة',
                    minLength: { value: 8, message: 'يجب أن تكون كلمة المرور 8 أحرف على الأقل' },
                  })}
                  className={`w-full rounded-xl border px-4 py-3 pe-12 text-slate-900 placeholder-slate-400 text-sm transition-all focus:outline-none focus:ring-2 focus:ring-indigo-400 focus:border-transparent ${
                    errors.plainTextPassword ? 'border-red-400 bg-red-50' : 'border-slate-200 bg-slate-50 hover:bg-white'
                  }`}
                />
                <button
                  type="button"
                  onClick={() => setShowPassword((s) => !s)}
                  className="absolute inset-y-0 end-3 flex items-center text-slate-400 hover:text-slate-600 transition-colors"
                  tabIndex={-1}
                  aria-label="إظهار/إخفاء كلمة المرور"
                >
                  {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                </button>
              </div>
              {errors.plainTextPassword && (
                <p className="text-xs text-red-500 mt-1">{errors.plainTextPassword.message}</p>
              )}
            </div>

            {/* Role Dropdown */}
            <div className="space-y-1.5">
              <label htmlFor="role" className="block text-sm font-semibold text-slate-700">
                الدور الوظيفي <span className="text-red-500">*</span>
              </label>
              <select
                id="role"
                {...register('role', { required: 'يجب اختيار الدور الوظيفي' })}
                className={`w-full rounded-xl border px-4 py-3 text-slate-900 text-sm transition-all focus:outline-none focus:ring-2 focus:ring-indigo-400 focus:border-transparent appearance-none cursor-pointer ${
                  errors.role ? 'border-red-400 bg-red-50' : 'border-slate-200 bg-slate-50 hover:bg-white'
                }`}
              >
                <option value="">-- اختر الدور --</option>
                {ROLE_OPTIONS.map((opt) => (
                  <option key={opt.value} value={opt.value}>
                    {opt.label}
                  </option>
                ))}
              </select>
              {errors.role && (
                <p className="text-xs text-red-500 mt-1">{errors.role.message}</p>
              )}
            </div>

            {/* Location Dropdown */}
            {!isGlobalRole && (
              <div className="space-y-1.5">
                <label htmlFor="locationId" className="block text-sm font-semibold text-slate-700">
                  الموقع / الفرع <span className="text-red-500">*</span>
                </label>
                <select
                  id="locationId"
                  disabled={locationsLoading}
                  {...register('locationId', { required: isGlobalRole ? false : 'يجب اختيار الموقع' })}
                  className={`w-full rounded-xl border px-4 py-3 text-slate-900 text-sm transition-all focus:outline-none focus:ring-2 focus:ring-indigo-400 focus:border-transparent appearance-none cursor-pointer disabled:opacity-60 disabled:cursor-not-allowed ${
                    errors.locationId ? 'border-red-400 bg-red-50' : 'border-slate-200 bg-slate-50 hover:bg-white'
                  }`}
                >
                  <option value="">
                    {locationsLoading ? 'جاري تحميل المواقع...' : '-- اختر الموقع --'}
                  </option>
                  {filteredLocations.map((loc) => (
                    <option key={loc.id} value={loc.id}>
                      {loc.locationName} {loc.locationType ? `(${loc.locationType})` : ''}
                    </option>
                  ))}
                </select>
                {errors.locationId && (
                  <p className="text-xs text-red-500 mt-1">{errors.locationId.message}</p>
                )}
                {filteredLocations.length === 0 && !locationsLoading && selectedRole !== '' && (
                  <p className="text-xs text-amber-600 mt-1">
                    لا توجد مواقع مسجلة لهذا الدور — يرجى إضافة موقع مناسب من وحدة المخزون أولاً
                  </p>
                )}
              </div>
            )}

            {/* Divider */}
            <div className="border-t border-slate-100 pt-2" />

            {/* Submit Button */}
            <button
              id="submit-assign-employee"
              type="submit"
              disabled={isSubmitting || locationsLoading}
              className={`w-full flex items-center justify-center gap-3 rounded-xl px-6 py-4 text-base font-bold text-white transition-all duration-300 shadow-lg ${
                isSubmitting || locationsLoading
                  ? 'bg-indigo-300 cursor-not-allowed shadow-none'
                  : 'bg-gradient-to-r from-indigo-600 to-purple-600 hover:from-indigo-500 hover:to-purple-500 hover:shadow-indigo-200 hover:-translate-y-0.5 active:translate-y-0'
              }`}
            >
              {isSubmitting ? (
                <>
                  <Loader2 className="w-5 h-5 animate-spin" />
                  جاري التسجيل...
                </>
              ) : (
                <>
                  <UserPlus className="w-5 h-5" />
                  تسجيل الموظف
                </>
              )}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}
