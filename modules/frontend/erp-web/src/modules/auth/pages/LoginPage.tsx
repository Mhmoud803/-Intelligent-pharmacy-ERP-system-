import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ArrowLeft, Lock, Mail, ShieldCheck } from 'lucide-react';
import { useAuth } from '../AuthContext';
import { extractRolesFromToken, getPostLoginPath } from '../authUtils';

export default function LoginPage() {
  const { login, isAuthenticated, roles } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    document.title = 'تسجيل الدخول - نظام ERP الصيدلية';
    document.documentElement.lang = 'ar';
    document.documentElement.dir = 'rtl';
    return () => {
      document.documentElement.lang = 'en';
      document.documentElement.dir = 'ltr';
    };
  }, []);

  useEffect(() => {
    if (isAuthenticated) {
      navigate(getPostLoginPath(roles), { replace: true });
    }
  }, [isAuthenticated, roles, navigate]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    try {
      const response = await fetch('http://localhost:8080/api/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username: email, password }),
      });

      if (!response.ok) {
        throw new Error('البريد الإلكتروني أو كلمة المرور غير صحيحة');
      }

      const data = await response.json();
      const tokenRoles =
        Array.isArray(data.roles) && data.roles.length > 0
          ? data.roles
          : extractRolesFromToken(data.token);

      login(data.token, tokenRoles);
      navigate(getPostLoginPath(tokenRoles), { replace: true });
    } catch (err: unknown) {
      const message =
        err instanceof Error ? err.message : 'فشل تسجيل الدخول. يرجى المحاولة مرة أخرى.';
      setError(message);
    } finally {
      setLoading(false);
    }
  };

  const inputBase =
    'block w-full rounded-xl border bg-white py-3 text-sm text-gray-900 shadow-sm transition-all duration-200 focus:outline-none pe-11 ps-4';
  const inputValid =
    'border-slate-200 hover:border-blue-300 focus:border-blue-500 focus:ring-2 focus:ring-blue-500/25';
  const inputInvalid =
    'border-red-300 text-red-900 placeholder-red-300 focus:border-red-500 focus:ring-2 focus:ring-red-500/25';

  return (
    <div className="min-h-screen bg-slate-50 font-sans text-gray-900" dir="rtl" lang="ar">
      <div className="flex min-h-screen flex-row-reverse">
        <div className="flex flex-1 flex-col justify-center px-4 py-12 sm:px-6 lg:flex-none lg:px-16 xl:px-24">
          <div className="mx-auto w-full max-w-md">
            <div className="mb-10 flex items-center gap-3">
              <div className="rounded-xl bg-blue-600 p-2.5 shadow-lg shadow-blue-600/25">
                <ShieldCheck className="h-8 w-8 text-white" aria-hidden="true" />
              </div>
              <div>
                <p className="text-sm font-medium text-blue-600">نظام ERP الصيدلية</p>
                <h1 className="text-2xl font-bold tracking-tight text-slate-900">
                  تسجيل الدخول - نظام ERP الصيدلية
                </h1>
              </div>
            </div>

            <div className="rounded-2xl border border-slate-200/80 bg-white p-8 shadow-xl shadow-slate-200/60">
              <h2 className="text-xl font-bold text-slate-900">مرحباً بعودتك</h2>
              <p className="mt-2 text-sm leading-relaxed text-slate-500">
                سجّل الدخول للوصول إلى لوحات التحكم والوحدات التشغيلية.
              </p>

              <form onSubmit={handleSubmit} className="mt-8 space-y-6" noValidate>
                {error && (
                  <div
                    className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm font-medium text-red-800"
                    role="alert"
                  >
                    {error}
                  </div>
                )}

                <div>
                  <label htmlFor="email" className="mb-1.5 block text-sm font-semibold text-slate-700">
                    البريد الإلكتروني
                  </label>
                  <div className="relative">
                    <div className="pointer-events-none absolute inset-y-0 end-0 flex items-center pe-3">
                      <Mail
                        className={`h-5 w-5 ${error ? 'text-red-400' : 'text-slate-400'}`}
                        aria-hidden="true"
                      />
                    </div>
                    <input
                      id="email"
                      name="email"
                      type="email"
                      autoComplete="email"
                      required
                      value={email}
                      onChange={(e) => setEmail(e.target.value)}
                      className={`${inputBase} ${error ? inputInvalid : inputValid}`}
                      placeholder="name@company.com"
                      dir="ltr"
                    />
                  </div>
                </div>

                <div>
                  <label htmlFor="password" className="mb-1.5 block text-sm font-semibold text-slate-700">
                    كلمة المرور
                  </label>
                  <div className="relative">
                    <div className="pointer-events-none absolute inset-y-0 end-0 flex items-center pe-3">
                      <Lock
                        className={`h-5 w-5 ${error ? 'text-red-400' : 'text-slate-400'}`}
                        aria-hidden="true"
                      />
                    </div>
                    <input
                      id="password"
                      name="password"
                      type="password"
                      autoComplete="current-password"
                      required
                      value={password}
                      onChange={(e) => setPassword(e.target.value)}
                      className={`${inputBase} ${error ? inputInvalid : inputValid}`}
                      placeholder="••••••••"
                      dir="ltr"
                    />
                  </div>
                </div>

                <button
                  type="submit"
                  disabled={loading}
                  className="group flex w-full items-center justify-center gap-2 rounded-xl border border-transparent bg-blue-600 py-3.5 text-sm font-bold text-white shadow-lg shadow-blue-600/30 transition-all hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-blue-500 focus:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-70"
                >
                  {loading ? 'جاري تسجيل الدخول...' : 'دخول'}
                  {!loading && (
                    <ArrowLeft className="h-5 w-5 transition-transform group-hover:-translate-x-0.5" />
                  )}
                </button>
              </form>
            </div>
          </div>
        </div>

        <div className="relative hidden flex-1 lg:block">
          <img
            className="absolute inset-0 h-full w-full object-cover"
            src="/login-bg.png"
            alt=""
            onError={(e) => {
              e.currentTarget.style.display = 'none';
            }}
          />
          <div className="absolute inset-0 bg-gradient-to-bl from-blue-950 via-blue-800/90 to-blue-600/80" />
          <div className="absolute inset-0 bg-[radial-gradient(circle_at_30%_20%,rgba(255,255,255,0.12),transparent_50%)]" />
          <div className="relative flex h-full flex-col justify-end p-12 text-white">
            <h2 className="max-w-lg text-3xl font-bold leading-snug drop-shadow-md">
              منصة ERP صيدلية الجيل القادم
            </h2>
            <p className="mt-4 max-w-md text-base leading-relaxed text-blue-100">
              إدارة المخزون والمستودعات والمشتريات بأمان على مستوى المؤسسات وأتمتة ذكية.
            </p>
          </div>
        </div>
      </div>
    </div>
  );
}
