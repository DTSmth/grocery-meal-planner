import { useState, useEffect, useCallback } from 'react'
import { format, startOfWeek, addDays, addWeeks, subWeeks } from 'date-fns'
import { ChevronLeft, ChevronRight, ShoppingCart, Plus, X, Minus } from 'lucide-react'
import { planApi, mealsApi, shoppingApi } from '../api'
import IngredientReviewModal from '../components/meals/IngredientReviewModal'

const fmtDate = (d) => format(d, 'yyyy-MM-dd')

export default function PlannerPage() {
  const [weekStart, setWeekStart] = useState(() => startOfWeek(new Date(), { weekStartsOn: 1 }))
  const [entries, setEntries] = useState([])
  const [meals, setMeals] = useState([])
  const [shoppingList, setShoppingList] = useState([])
  const [showShopping, setShowShopping] = useState(false)
  const [addingTo, setAddingTo] = useState(null) // date string
  const [reviewModal, setReviewModal] = useState(null)
  const [loading, setLoading] = useState(true)

  const weekEnd = addDays(weekStart, 6)
  const days = Array.from({ length: 7 }, (_, i) => addDays(weekStart, i))

  const loadWeek = useCallback(async () => {
    setLoading(true)
    try {
      const [entriesData, mealsData] = await Promise.all([
        planApi.getWeek(fmtDate(weekStart), fmtDate(weekEnd)),
        mealsApi.list(),
      ])
      setEntries(entriesData)
      setMeals(mealsData)
    } finally {
      setLoading(false)
    }
  }, [weekStart])

  useEffect(() => { loadWeek() }, [loadWeek])

  // Listen for SSE plan updates
  useEffect(() => {
    const handler = () => loadWeek()
    window.addEventListener('sse:plan.updated', handler)
    window.addEventListener('sse:meal.added', handler)
    return () => {
      window.removeEventListener('sse:plan.updated', handler)
      window.removeEventListener('sse:meal.added', handler)
    }
  }, [loadWeek])

  // Listen for SSE parse.complete
  useEffect(() => {
    const handler = (e) => setReviewModal(e.detail)
    window.addEventListener('sse:parse.complete', handler)
    return () => window.removeEventListener('sse:parse.complete', handler)
  }, [])

  const loadShopping = async () => {
    const data = await shoppingApi.get(fmtDate(weekStart), fmtDate(weekEnd))
    setShoppingList(data)
    setShowShopping(true)
  }

  const addMeal = async (mealId, date) => {
    const meal = meals.find(m => m.id === mealId)
    await planApi.addEntry({ mealId, date, servingScale: meal?.defaultServings || 4 })
    setAddingTo(null)
    loadWeek()
  }

  const removeEntry = async (id) => {
    await planApi.removeEntry(id)
    setEntries(prev => prev.filter(e => e.id !== id))
  }

  const changeServings = async (entry, delta) => {
    const newScale = Math.max(1, entry.servingScale + delta)
    await planApi.updateServings(entry.id, newScale)
    setEntries(prev => prev.map(e => e.id === entry.id ? { ...e, servingScale: newScale } : e))
  }

  const entriesForDay = (day) =>
    entries.filter(e => e.plannedDate === fmtDate(day))

  return (
    <div className="p-6">
      {/* Header */}
      <div className="flex items-center justify-between mb-6">
        <div className="flex items-center gap-3">
          <button onClick={() => setWeekStart(w => subWeeks(w, 1))}
            className="p-1.5 rounded-lg hover:bg-gray-100 transition-colors">
            <ChevronLeft size={18} />
          </button>
          <h2 className="font-semibold text-gray-900">
            {format(weekStart, 'MMM d')} – {format(weekEnd, 'MMM d, yyyy')}
          </h2>
          <button onClick={() => setWeekStart(w => addWeeks(w, 1))}
            className="p-1.5 rounded-lg hover:bg-gray-100 transition-colors">
            <ChevronRight size={18} />
          </button>
        </div>
        <button
          onClick={loadShopping}
          className="flex items-center gap-2 px-4 py-2 bg-brand-600 text-white rounded-lg text-sm font-medium hover:bg-brand-700 transition-colors"
        >
          <ShoppingCart size={16} />
          Shopping List
        </button>
      </div>

      {/* Calendar grid */}
      <div className="grid grid-cols-7 gap-3">
        {days.map(day => {
          const dayEntries = entriesForDay(day)
          const isToday = fmtDate(day) === fmtDate(new Date())
          return (
            <div key={day.toISOString()} className="bg-white rounded-xl border border-gray-200 p-3 min-h-40">
              <div className={`text-xs font-semibold mb-2 ${isToday ? 'text-brand-600' : 'text-gray-500'}`}>
                <div>{format(day, 'EEE')}</div>
                <div className={`text-lg font-bold ${isToday ? 'text-brand-600' : 'text-gray-900'}`}>
                  {format(day, 'd')}
                </div>
              </div>

              <div className="space-y-1.5">
                {dayEntries.map(entry => (
                  <div key={entry.id} className="bg-brand-50 border border-brand-100 rounded-lg p-2">
                    <div className="flex items-start justify-between gap-1">
                      <p className="text-xs font-medium text-brand-800 leading-tight">{entry.mealName}</p>
                      <button onClick={() => removeEntry(entry.id)}
                        className="text-brand-400 hover:text-red-500 flex-shrink-0 mt-0.5">
                        <X size={12} />
                      </button>
                    </div>
                    <div className="flex items-center gap-1 mt-1">
                      <button onClick={() => changeServings(entry, -1)}
                        className="w-5 h-5 flex items-center justify-center rounded bg-brand-100 hover:bg-brand-200 text-brand-600">
                        <Minus size={10} />
                      </button>
                      <span className="text-xs text-brand-600 font-medium min-w-8 text-center">
                        {entry.servingScale} srv
                      </span>
                      <button onClick={() => changeServings(entry, 1)}
                        className="w-5 h-5 flex items-center justify-center rounded bg-brand-100 hover:bg-brand-200 text-brand-600">
                        <Plus size={10} />
                      </button>
                    </div>
                  </div>
                ))}
              </div>

              {/* Add meal */}
              {addingTo === fmtDate(day) ? (
                <div className="mt-2">
                  <select onChange={e => e.target.value && addMeal(e.target.value, fmtDate(day))}
                    className="w-full text-xs border border-gray-200 rounded-lg p-1.5 focus:outline-none focus:ring-1 focus:ring-brand-500">
                    <option value="">Select meal…</option>
                    {meals.map(m => (
                      <option key={m.id} value={m.id}>{m.name}</option>
                    ))}
                  </select>
                  <button onClick={() => setAddingTo(null)}
                    className="text-xs text-gray-400 hover:text-gray-600 mt-1">Cancel</button>
                </div>
              ) : (
                <button onClick={() => setAddingTo(fmtDate(day))}
                  className="mt-2 w-full text-xs text-gray-400 hover:text-brand-600 flex items-center gap-1 py-1 hover:bg-gray-50 rounded transition-colors">
                  <Plus size={12} /> Add meal
                </button>
              )}
            </div>
          )
        })}
      </div>

      {/* Shopping list panel */}
      {showShopping && (
        <ShoppingListPanel items={shoppingList} onClose={() => setShowShopping(false)} />
      )}

      {/* Ingredient review modal (from SSE parse.complete) */}
      {reviewModal && (
        <IngredientReviewModal
          data={reviewModal}
          onSave={() => { setReviewModal(null); loadWeek() }}
          onClose={() => setReviewModal(null)}
        />
      )}
    </div>
  )
}

function ShoppingListPanel({ items, onClose }) {
  const needed = items.filter(i => !i.covered)
  const covered = items.filter(i => i.covered)

  const fmtQty = (item) => {
    if (!item.quantity) return 'as needed'
    return `${Number(item.quantity).toFixed(item.quantity % 1 === 0 ? 0 : 1)} ${item.unit || ''}`
  }

  return (
    <div className="fixed inset-y-0 right-0 w-80 bg-white border-l border-gray-200 shadow-xl flex flex-col z-20">
      <div className="flex items-center justify-between p-4 border-b border-gray-100">
        <h3 className="font-semibold text-gray-900 flex items-center gap-2">
          <ShoppingCart size={16} /> Shopping List
        </h3>
        <button onClick={onClose} className="text-gray-400 hover:text-gray-600"><X size={18} /></button>
      </div>

      <div className="flex-1 overflow-y-auto p-4 space-y-4">
        {needed.length === 0 && covered.length === 0 && (
          <p className="text-sm text-gray-400 text-center py-8">
            Add meals to your week plan to see the shopping list.
          </p>
        )}

        {needed.length > 0 && (
          <div>
            <h4 className="text-xs font-semibold text-gray-500 uppercase tracking-wide mb-2">
              Need to buy ({needed.length})
            </h4>
            <div className="space-y-1">
              {needed.map((item, i) => (
                <div key={i} className={`flex justify-between text-sm py-1.5 border-b border-gray-50 ${item.flagged ? 'text-amber-700' : 'text-gray-700'}`}>
                  <span className="font-medium">
                    {item.canonicalName}
                    {item.flagged && <span className="ml-1 text-xs">⚠️</span>}
                    {item.partial && <span className="ml-1 text-xs text-amber-600">(partial)</span>}
                  </span>
                  <span className="text-gray-500 text-xs">{fmtQty(item)}</span>
                </div>
              ))}
            </div>
          </div>
        )}

        {covered.length > 0 && (
          <div>
            <h4 className="text-xs font-semibold text-gray-400 uppercase tracking-wide mb-2">
              Already have ({covered.length})
            </h4>
            <div className="space-y-1">
              {covered.map((item, i) => (
                <div key={i} className="flex justify-between text-sm py-1.5 text-gray-400 line-through">
                  <span>{item.canonicalName}</span>
                  <span className="text-xs">{fmtQty(item)}</span>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  )
}
