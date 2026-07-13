import { Link, useLocation } from 'react-router-dom'
import { useAuth } from '../../hooks/useAuth'
import { CalendarDays, BookOpen, ShoppingBasket, Lightbulb, Users, LogOut } from 'lucide-react'

const nav = [
  { to: '/',            label: 'Planner',     Icon: CalendarDays },
  { to: '/library',     label: 'Library',     Icon: BookOpen },
  { to: '/pantry',      label: 'Pantry',      Icon: ShoppingBasket },
  { to: '/suggestions', label: 'Suggestions', Icon: Lightbulb },
  { to: '/household',   label: 'Household',   Icon: Users },
]

export default function Layout({ children }) {
  const { pathname } = useLocation()
  const { logout, user } = useAuth()

  return (
    <div className="min-h-screen flex">
      {/* Sidebar */}
      <aside className="w-56 bg-white border-r border-gray-200 flex flex-col">
        <div className="p-4 border-b border-gray-100">
          <h1 className="text-lg font-bold text-brand-600">🥦 Grocery Planner</h1>
          <p className="text-xs text-gray-500 mt-0.5 truncate">{user?.displayName}</p>
        </div>

        <nav className="flex-1 p-3 space-y-0.5">
          {nav.map(({ to, label, Icon }) => (
            <Link
              key={to}
              to={to}
              className={`flex items-center gap-3 px-3 py-2 rounded-lg text-sm font-medium transition-colors ${
                pathname === to
                  ? 'bg-brand-50 text-brand-700'
                  : 'text-gray-600 hover:bg-gray-50 hover:text-gray-900'
              }`}
            >
              <Icon size={16} />
              {label}
            </Link>
          ))}
        </nav>

        <div className="p-3 border-t border-gray-100">
          <button
            onClick={logout}
            className="flex items-center gap-3 w-full px-3 py-2 rounded-lg text-sm text-gray-500 hover:text-red-600 hover:bg-red-50 transition-colors"
          >
            <LogOut size={16} />
            Sign out
          </button>
        </div>
      </aside>

      {/* Main content */}
      <main className="flex-1 overflow-auto">
        {children}
      </main>
    </div>
  )
}
