import { useState, useEffect } from 'react'
import { Lightbulb, RefreshCw, ShoppingBasket, CheckCircle2 } from 'lucide-react'
import { suggestionsApi } from '../api'

export default function SuggestionsPage() {
  const [suggestions, setSuggestions] = useState([])
  const [loading, setLoading] = useState(true)

  const load = async () => {
    setLoading(true)
    try {
      setSuggestions(await suggestionsApi.get())
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { load() }, [])

  // Refresh when pantry or meals change via SSE
  useEffect(() => {
    const handler = () => load()
    window.addEventListener('sse:pantry.updated', handler)
    window.addEventListener('sse:meal.added', handler)
    return () => {
      window.removeEventListener('sse:pantry.updated', handler)
      window.removeEventListener('sse:meal.added', handler)
    }
  }, [])

  const canMake = suggestions.filter(s => s.missingIngredients === 0)
  const almostReady = suggestions.filter(s => s.missingIngredients > 0 && s.missingIngredients <= 3)
  const others = suggestions.filter(s => s.missingIngredients > 3)

  return (
    <div className="p-6">
      <div className="flex items-center justify-between mb-6">
        <div>
          <h2 className="text-xl font-bold text-gray-900">What Can I Make?</h2>
          <p className="text-sm text-gray-500 mt-0.5">
            Ranked by how many ingredients you already have
          </p>
        </div>
        <button
          onClick={load}
          disabled={loading}
          className="flex items-center gap-2 px-3 py-2 border border-gray-200 rounded-lg text-sm text-gray-600 hover:bg-gray-50 transition-colors disabled:opacity-50"
        >
          <RefreshCw size={14} className={loading ? 'animate-spin' : ''} />
          Refresh
        </button>
      </div>

      {loading ? (
        <div className="text-center py-12 text-gray-400 text-sm">Loading suggestions…</div>
      ) : suggestions.length === 0 ? (
        <EmptyState />
      ) : (
        <div className="space-y-6">
          {canMake.length > 0 && (
            <Section
              title="Ready to make"
              subtitle="You have all the ingredients"
              icon={<CheckCircle2 size={16} className="text-green-500" />}
              items={canMake}
              variant="ready"
            />
          )}
          {almostReady.length > 0 && (
            <Section
              title="Almost there"
              subtitle="1–3 ingredients away"
              icon={<Lightbulb size={16} className="text-amber-500" />}
              items={almostReady}
              variant="almost"
            />
          )}
          {others.length > 0 && (
            <Section
              title="Need more shopping"
              subtitle="4+ ingredients missing"
              icon={<ShoppingBasket size={16} className="text-gray-400" />}
              items={others}
              variant="other"
            />
          )}
        </div>
      )}
    </div>
  )
}

function Section({ title, subtitle, icon, items, variant }) {
  const variantStyles = {
    ready: 'border-green-200 bg-green-50',
    almost: 'border-amber-200 bg-amber-50',
    other: 'border-gray-200 bg-gray-50',
  }
  const badgeStyles = {
    ready: 'bg-green-100 text-green-700',
    almost: 'bg-amber-100 text-amber-700',
    other: 'bg-gray-100 text-gray-500',
  }

  return (
    <div>
      <div className="flex items-center gap-2 mb-3">
        {icon}
        <h3 className="font-semibold text-gray-900">{title}</h3>
        <span className="text-xs text-gray-400">— {subtitle}</span>
      </div>
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
        {items.map(s => (
          <div
            key={s.id}
            className={`border rounded-xl p-4 ${variantStyles[variant]}`}
          >
            <p className="font-medium text-gray-900 mb-2">{s.name}</p>
            <div className="flex items-center justify-between">
              <span className="text-xs text-gray-500">
                {s.haveIngredients} / {s.totalIngredients} ingredients on hand
              </span>
              {s.missingIngredients > 0 && (
                <span className={`text-xs font-medium px-2 py-0.5 rounded-full ${badgeStyles[variant]}`}>
                  −{s.missingIngredients}
                </span>
              )}
              {s.missingIngredients === 0 && (
                <span className={`text-xs font-medium px-2 py-0.5 rounded-full ${badgeStyles[variant]}`}>
                  ready!
                </span>
              )}
            </div>
            {/* Progress bar */}
            <div className="mt-2.5 h-1.5 bg-white/60 rounded-full overflow-hidden">
              <div
                className={`h-full rounded-full transition-all ${
                  variant === 'ready' ? 'bg-green-500' :
                  variant === 'almost' ? 'bg-amber-400' : 'bg-gray-300'
                }`}
                style={{ width: `${Math.round((s.haveIngredients / s.totalIngredients) * 100)}%` }}
              />
            </div>
          </div>
        ))}
      </div>
    </div>
  )
}

function EmptyState() {
  return (
    <div className="text-center py-16 text-gray-400">
      <Lightbulb size={32} className="mx-auto mb-3 text-gray-300" />
      <p className="font-medium text-gray-600 mb-1">No meals in your library yet</p>
      <p className="text-sm">
        Add meals to your library and stock your pantry to get suggestions here.
      </p>
    </div>
  )
}
