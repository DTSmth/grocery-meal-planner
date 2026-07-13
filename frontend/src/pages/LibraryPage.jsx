import { useState, useEffect } from 'react'
import { Plus, Link2, Search, Trash2, ChevronDown, ChevronUp, X, AlertTriangle } from 'lucide-react'
import { mealsApi } from '../api'

export default function LibraryPage() {
  const [meals, setMeals] = useState([])
  const [loading, setLoading] = useState(true)
  const [search, setSearch] = useState('')
  const [expanded, setExpanded] = useState(null)
  const [showImport, setShowImport] = useState(false)
  const [showCreate, setShowCreate] = useState(false)

  const load = async () => {
    setLoading(true)
    try {
      setMeals(await mealsApi.list())
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { load() }, [])

  // Listen for SSE meal.added (async recipe parse)
  useEffect(() => {
    const handler = () => load()
    window.addEventListener('sse:meal.added', handler)
    return () => window.removeEventListener('sse:meal.added', handler)
  }, [])

  const deleteMeal = async (id) => {
    if (!confirm('Delete this meal from your library?')) return
    await mealsApi.delete(id)
    setMeals(prev => prev.filter(m => m.id !== id))
  }

  const filtered = meals.filter(m =>
    m.name.toLowerCase().includes(search.toLowerCase())
  )

  return (
    <div className="p-6">
      <div className="flex items-center justify-between mb-6">
        <div>
          <h2 className="text-xl font-bold text-gray-900">Meal Library</h2>
          <p className="text-sm text-gray-500 mt-0.5">{meals.length} meal{meals.length !== 1 ? 's' : ''} saved</p>
        </div>
        <div className="flex items-center gap-2">
          <button
            onClick={() => setShowImport(true)}
            className="flex items-center gap-2 px-3 py-2 border border-gray-200 rounded-lg text-sm text-gray-600 hover:bg-gray-50 transition-colors"
          >
            <Link2 size={14} /> Import URL
          </button>
          <button
            onClick={() => setShowCreate(true)}
            className="flex items-center gap-2 px-3 py-2 bg-brand-600 text-white rounded-lg text-sm font-medium hover:bg-brand-700 transition-colors"
          >
            <Plus size={14} /> New Meal
          </button>
        </div>
      </div>

      {/* Search */}
      <div className="relative mb-4">
        <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" />
        <input
          type="text"
          placeholder="Search meals…"
          value={search}
          onChange={e => setSearch(e.target.value)}
          className="w-full pl-8 pr-3 py-2 border border-gray-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
        />
      </div>

      {loading ? (
        <div className="text-center py-12 text-gray-400 text-sm">Loading…</div>
      ) : filtered.length === 0 ? (
        <div className="text-center py-12 text-gray-400">
          <p className="text-sm">{search ? 'No meals match your search.' : 'No meals yet. Import a recipe URL or create one manually.'}</p>
        </div>
      ) : (
        <div className="space-y-2">
          {filtered.map(meal => (
            <MealCard
              key={meal.id}
              meal={meal}
              expanded={expanded === meal.id}
              onToggle={() => setExpanded(expanded === meal.id ? null : meal.id)}
              onDelete={() => deleteMeal(meal.id)}
              onUpdated={load}
            />
          ))}
        </div>
      )}

      {showImport && <ImportUrlModal onClose={() => setShowImport(false)} />}
      {showCreate && <CreateMealModal onClose={() => setShowCreate(false)} onCreated={load} />}
    </div>
  )
}

function MealCard({ meal, expanded, onToggle, onDelete, onUpdated }) {
  return (
    <div className="bg-white border border-gray-200 rounded-xl overflow-hidden">
      <div className="flex items-center justify-between p-4">
        <button onClick={onToggle} className="flex items-center gap-3 flex-1 text-left min-w-0">
          <div className="min-w-0">
            <p className="font-medium text-gray-900">{meal.name}</p>
            <p className="text-xs text-gray-400 mt-0.5">
              {meal.ingredients?.length || 0} ingredient{(meal.ingredients?.length || 0) !== 1 ? 's' : ''} · {meal.defaultServings || 4} servings
            </p>
          </div>
          <span className="flex-shrink-0 text-gray-400">
            {expanded ? <ChevronUp size={16} /> : <ChevronDown size={16} />}
          </span>
        </button>
        <button
          onClick={e => { e.stopPropagation(); onDelete() }}
          className="ml-3 text-gray-300 hover:text-red-500 flex-shrink-0 transition-colors"
        >
          <Trash2 size={15} />
        </button>
      </div>

      {expanded && meal.ingredients && (
        <div className="border-t border-gray-100 px-4 pb-4">
          <table className="w-full mt-3 text-sm">
            <thead>
              <tr className="text-xs text-gray-400 uppercase tracking-wide">
                <th className="text-left pb-1.5">Ingredient</th>
                <th className="text-right pb-1.5 w-16">Qty</th>
                <th className="text-left pb-1.5 pl-2 w-20">Unit</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-50">
              {meal.ingredients.map((ing, i) => (
                <tr key={i}>
                  <td className="py-1.5 text-gray-700">{ing.canonicalName}</td>
                  <td className="py-1.5 text-right text-gray-500">
                    {ing.quantity ? Number(ing.quantity).toFixed(ing.quantity % 1 === 0 ? 0 : 1) : '—'}
                  </td>
                  <td className="py-1.5 pl-2 text-gray-400">{ing.unit || ''}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}

function ImportUrlModal({ onClose }) {
  const [url, setUrl] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [submitted, setSubmitted] = useState(false)
  const [error, setError] = useState('')

  const handleSubmit = async (e) => {
    e.preventDefault()
    setError('')
    setSubmitting(true)
    try {
      await mealsApi.importUrl(url.trim())
      setSubmitted(true)
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to start import')
      setSubmitting(false)
    }
  }

  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
      <div className="bg-white rounded-xl shadow-xl w-full max-w-md">
        <div className="flex items-center justify-between p-5 border-b border-gray-100">
          <h2 className="font-semibold text-gray-900">Import Recipe URL</h2>
          <button onClick={onClose} className="text-gray-400 hover:text-gray-600"><X size={18} /></button>
        </div>

        <div className="p-5">
          {submitted ? (
            <div className="text-center py-4">
              <div className="w-12 h-12 bg-brand-50 rounded-full flex items-center justify-center mx-auto mb-3">
                <Link2 size={20} className="text-brand-600" />
              </div>
              <p className="font-medium text-gray-900 mb-1">Parsing recipe…</p>
              <p className="text-sm text-gray-500">
                This may take a few seconds. You'll see a review modal when it's ready —
                you don't need to stay on this page.
              </p>
              <button onClick={onClose} className="mt-4 px-4 py-2 bg-brand-600 text-white rounded-lg text-sm font-medium hover:bg-brand-700">
                Got it
              </button>
            </div>
          ) : (
            <form onSubmit={handleSubmit} className="space-y-4">
              {error && (
                <div className="flex items-center gap-2 p-3 bg-red-50 text-red-700 rounded-lg text-sm">
                  <AlertTriangle size={14} className="flex-shrink-0" />
                  {error}
                </div>
              )}
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Recipe URL</label>
                <input
                  type="url"
                  value={url}
                  onChange={e => setUrl(e.target.value)}
                  placeholder="https://www.allrecipes.com/recipe/…"
                  required
                  autoFocus
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
                />
                <p className="text-xs text-gray-400 mt-1">AI will extract ingredients from the page</p>
              </div>
              <div className="flex items-center justify-end gap-3">
                <button type="button" onClick={onClose} className="px-4 py-2 text-sm text-gray-600 hover:text-gray-900">
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={submitting}
                  className="px-4 py-2 bg-brand-600 text-white rounded-lg text-sm font-medium hover:bg-brand-700 disabled:opacity-50 transition-colors"
                >
                  {submitting ? 'Submitting…' : 'Import'}
                </button>
              </div>
            </form>
          )}
        </div>
      </div>
    </div>
  )
}

function CreateMealModal({ onClose, onCreated }) {
  const [name, setName] = useState('')
  const [defaultServings, setDefaultServings] = useState(4)
  const [ingredients, setIngredients] = useState([
    { canonicalName: '', quantity: '', unit: '' }
  ])
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')

  const updateIng = (i, field, val) =>
    setIngredients(prev => prev.map((ing, idx) => idx === i ? { ...ing, [field]: val } : ing))

  const addRow = () =>
    setIngredients(prev => [...prev, { canonicalName: '', quantity: '', unit: '' }])

  const removeRow = (i) =>
    setIngredients(prev => prev.filter((_, idx) => idx !== i))

  const handleSave = async (e) => {
    e.preventDefault()
    const valid = ingredients.filter(i => i.canonicalName.trim())
    if (!name.trim()) { setError('Name is required'); return }
    if (valid.length === 0) { setError('Add at least one ingredient'); return }
    setSaving(true)
    setError('')
    try {
      await mealsApi.create({
        name: name.trim(),
        defaultServings,
        ingredients: valid.map(i => ({
          canonicalName: i.canonicalName.trim(),
          rawText: i.canonicalName.trim(),
          quantity: i.quantity ? parseFloat(i.quantity) : null,
          unit: i.unit.trim() || null,
        }))
      })
      onCreated()
      onClose()
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to save meal')
      setSaving(false)
    }
  }

  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
      <div className="bg-white rounded-xl shadow-xl w-full max-w-lg max-h-[90vh] flex flex-col">
        <div className="flex items-center justify-between p-5 border-b border-gray-100">
          <h2 className="font-semibold text-gray-900">Create Meal</h2>
          <button onClick={onClose} className="text-gray-400 hover:text-gray-600"><X size={18} /></button>
        </div>

        <form onSubmit={handleSave} className="flex-1 overflow-y-auto">
          <div className="p-5 space-y-4">
            {error && (
              <div className="p-3 bg-red-50 text-red-700 rounded-lg text-sm">{error}</div>
            )}

            <div className="flex gap-3">
              <div className="flex-1">
                <label className="block text-sm font-medium text-gray-700 mb-1">Meal Name</label>
                <input
                  type="text"
                  value={name}
                  onChange={e => setName(e.target.value)}
                  required
                  autoFocus
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
                />
              </div>
              <div className="w-24">
                <label className="block text-sm font-medium text-gray-700 mb-1">Servings</label>
                <input
                  type="number"
                  min="1"
                  max="99"
                  value={defaultServings}
                  onChange={e => setDefaultServings(parseInt(e.target.value) || 4)}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
                />
              </div>
            </div>

            <div>
              <div className="flex items-center justify-between mb-2">
                <label className="block text-sm font-medium text-gray-700">Ingredients</label>
                <button type="button" onClick={addRow}
                  className="text-xs text-brand-600 hover:text-brand-700 font-medium">
                  + Add row
                </button>
              </div>
              <div className="border border-gray-200 rounded-lg overflow-hidden">
                <table className="w-full text-sm">
                  <thead>
                    <tr className="bg-gray-50 border-b border-gray-200">
                      <th className="text-left px-3 py-2 text-xs font-semibold text-gray-500">Ingredient</th>
                      <th className="text-left px-3 py-2 text-xs font-semibold text-gray-500 w-20">Qty</th>
                      <th className="text-left px-3 py-2 text-xs font-semibold text-gray-500 w-24">Unit</th>
                      <th className="w-8"></th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100">
                    {ingredients.map((ing, i) => (
                      <tr key={i}>
                        <td className="px-3 py-1.5">
                          <input
                            type="text"
                            value={ing.canonicalName}
                            onChange={e => updateIng(i, 'canonicalName', e.target.value)}
                            placeholder="e.g. chicken breast"
                            className="w-full border-0 bg-transparent text-sm focus:outline-none"
                          />
                        </td>
                        <td className="px-3 py-1.5">
                          <input
                            type="number"
                            min="0"
                            step="any"
                            value={ing.quantity}
                            onChange={e => updateIng(i, 'quantity', e.target.value)}
                            placeholder="—"
                            className="w-full border-0 bg-transparent text-sm focus:outline-none"
                          />
                        </td>
                        <td className="px-3 py-1.5">
                          <input
                            type="text"
                            value={ing.unit}
                            onChange={e => updateIng(i, 'unit', e.target.value)}
                            placeholder="—"
                            className="w-full border-0 bg-transparent text-sm focus:outline-none"
                          />
                        </td>
                        <td className="px-2 py-1.5">
                          {ingredients.length > 1 && (
                            <button type="button" onClick={() => removeRow(i)}
                              className="text-gray-300 hover:text-red-500 transition-colors">
                              <X size={14} />
                            </button>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>

          <div className="flex items-center justify-end gap-3 p-5 border-t border-gray-100">
            <button type="button" onClick={onClose} className="px-4 py-2 text-sm text-gray-600 hover:text-gray-900">
              Cancel
            </button>
            <button
              type="submit"
              disabled={saving}
              className="px-4 py-2 bg-brand-600 text-white rounded-lg text-sm font-medium hover:bg-brand-700 disabled:opacity-50 transition-colors"
            >
              {saving ? 'Saving…' : 'Save Meal'}
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}
